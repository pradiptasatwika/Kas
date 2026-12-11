package com.example.data.backup

import com.example.data.local.FlowType
import com.example.util.DateUtils
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory
import kotlin.math.abs
import kotlin.math.roundToLong

data class ImportedTransactionRow(
    val txDate: String,
    val occurredAt: Long,
    val bookName: String,
    val currency: String,
    val flowType: String,
    val categoryName: String,
    val amount: Long,
    val note: String
)

data class SpreadsheetImportPreview(
    val sourceFormat: String, // "Excel (.xlsx)" or "CSV (.csv)"
    val fileName: String,
    val sheetNames: List<String>,
    val detectedBooks: List<String>,
    val detectedCategories: List<Pair<String, String>>, // (name, flowType)
    val transactions: List<ImportedTransactionRow>,
    val totalInflow: Long,
    val totalOutflow: Long,
    val skippedRows: Int
)

sealed class SpreadsheetParseResult {
    data class Valid(val preview: SpreadsheetImportPreview) : SpreadsheetParseResult()
    data class Invalid(val errorMessage: String) : SpreadsheetParseResult()
}

private data class RawSheet(
    val name: String,
    val rows: List<List<String>>
)

private data class ColumnMap(
    val dateCol: Int = -1,
    val timeCol: Int = -1,
    val bookCol: Int = -1,
    val flowTypeCol: Int = -1,
    val categoryCol: Int = -1,
    val amountCol: Int = -1,
    val inflowCol: Int = -1,
    val outflowCol: Int = -1,
    val currencyCol: Int = -1,
    val noteCol: Int = -1
) {
    fun hasAnyAmountColumn(): Boolean = amountCol >= 0 || inflowCol >= 0 || outflowCol >= 0
    fun score(): Int {
        var s = 0
        if (dateCol >= 0) s += 2
        if (amountCol >= 0) s += 3
        if (inflowCol >= 0) s += 3
        if (outflowCol >= 0) s += 3
        if (flowTypeCol >= 0) s += 2
        if (categoryCol >= 0) s += 2
        if (bookCol >= 0) s += 2
        if (noteCol >= 0) s += 1
        return s
    }
}

object ExcelImportManager {

    private val indonesianMonths = mapOf(
        "jan" to 1, "januari" to 1, "january" to 1,
        "feb" to 2, "februari" to 2, "february" to 2,
        "mar" to 3, "maret" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "mei" to 5, "may" to 5,
        "jun" to 6, "juni" to 6, "june" to 6,
        "jul" to 7, "juli" to 7, "july" to 7,
        "agu" to 8, "agt" to 8, "agustus" to 8, "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "okt" to 10, "oktober" to 10, "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "des" to 12, "desember" to 12, "dec" to 12, "december" to 12
    )

    private val builtInDateFormatIds = setOf(
        14, 15, 16, 17, 18, 19, 20, 21, 22, 45, 46, 47
    )

    fun isXlsxBytes(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    private fun isLegacyXlsBytes(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
    }

    fun parseSpreadsheetBytes(
        bytes: ByteArray,
        fileName: String = "spreadsheet",
        defaultBookName: String = "Kas Harian"
    ): SpreadsheetParseResult {
        if (bytes.isEmpty()) {
            return SpreadsheetParseResult.Invalid("File yang dipilih kosong.")
        }
        if (isLegacyXlsBytes(bytes)) {
            return SpreadsheetParseResult.Invalid(
                "Format Excel lama (.xls) belum didukung langsung. Buka file di Excel/Google Sheets lalu simpan ulang sebagai Excel (.xlsx) atau CSV (.csv)."
            )
        }

        return try {
            val (formatLabel, sheets) = if (isXlsxBytes(bytes)) {
                "Excel (.xlsx)" to parseXlsxWorkbook(bytes)
            } else {
                val text = bytes.toString(Charsets.UTF_8)
                "CSV (.csv)" to listOf(RawSheet(name = defaultBookName, rows = parseCsvRows(text)))
            }

            if (sheets.isEmpty() || sheets.all { it.rows.isEmpty() }) {
                return SpreadsheetParseResult.Invalid("Tidak ditemukan data baris di dalam file $formatLabel.")
            }

            extractTransactionsFromSheets(
                formatLabel = formatLabel,
                fileName = fileName,
                sheets = sheets,
                defaultBookName = defaultBookName
            )
        } catch (e: Exception) {
            SpreadsheetParseResult.Invalid(
                "Gagal membaca file Excel/CSV: ${e.localizedMessage ?: "format file tidak valid"}"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Zero-Dependency OOXML (.xlsx) Parser using ZipInputStream + SAXParser
    // -------------------------------------------------------------------------

    private fun parseXlsxWorkbook(bytes: ByteArray): List<RawSheet> {
        val zipEntries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalizedName = entry.name.trimStart('/')
                    if (
                        normalizedName == "xl/sharedStrings.xml" ||
                        normalizedName == "xl/workbook.xml" ||
                        normalizedName == "xl/_rels/workbook.xml.rels" ||
                        normalizedName == "xl/styles.xml" ||
                        (normalizedName.startsWith("xl/worksheets/") && normalizedName.endsWith(".xml"))
                    ) {
                        zipEntries[normalizedName] = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = zipEntries["xl/sharedStrings.xml"]
            ?.let { parseSharedStringsXml(it) }
            ?: emptyList()

        val dateStyleIndices = zipEntries["xl/styles.xml"]
            ?.let { parseDateStyleIndices(it) }
            ?: emptySet()

        val relTargets = zipEntries["xl/_rels/workbook.xml.rels"]
            ?.let { parseWorkbookRelsXml(it) }
            ?: emptyMap()

        val sheetDescriptors = zipEntries["xl/workbook.xml"]
            ?.let { parseWorkbookSheetsXml(it, relTargets) }
            ?: emptyList()

        val orderedSheets = if (sheetDescriptors.isNotEmpty()) {
            sheetDescriptors
        } else {
            zipEntries.keys
                .filter { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }
                .sorted()
                .mapIndexed { idx, path -> "Sheet${idx + 1}" to path }
        }

        val result = mutableListOf<RawSheet>()
        for ((sheetName, path) in orderedSheets) {
            val xmlBytes = zipEntries[path] ?: continue
            val rows = parseWorksheetXml(xmlBytes, sharedStrings, dateStyleIndices)
            if (rows.isNotEmpty()) {
                result.add(RawSheet(name = sheetName, rows = rows))
            }
        }
        return result
    }

    private fun newSaxParser() = SAXParserFactory.newInstance().apply {
        isNamespaceAware = false
        try {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        } catch (_: Exception) {
            // Some Android SAX implementations don't support Xerces-specific features
        }
    }.newSAXParser()

    private fun parseSharedStringsXml(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val handler = object : DefaultHandler() {
            private var inSi = false
            private var inT = false
            private val currentSi = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes?) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "si" -> {
                        inSi = true
                        currentSi.setLength(0)
                    }
                    "t" -> if (inSi) inT = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inSi && inT) {
                    currentSi.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "t" -> inT = false
                    "si" -> {
                        strings.add(currentSi.toString())
                        inSi = false
                    }
                }
            }
        }
        newSaxParser().parse(ByteArrayInputStream(xmlBytes), handler)
        return strings
    }

    private fun parseDateStyleIndices(xmlBytes: ByteArray): Set<Int> {
        val customDateFmtIds = mutableSetOf<Int>()
        val dateStyleXfIndices = mutableSetOf<Int>()

        val handler = object : DefaultHandler() {
            private var inCellXfs = false
            private var xfIndex = 0

            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes?) {
                val tag = qName.substringAfter(':')
                when (tag) {
                    "numFmt" -> {
                        val id = attributes?.getValue("numFmtId")?.toIntOrNull()
                        val code = attributes?.getValue("formatCode")?.lowercase(Locale.US).orEmpty()
                        if (id != null && looksLikeExcelDateFormat(code)) {
                            customDateFmtIds.add(id)
                        }
                    }
                    "cellXfs" -> {
                        inCellXfs = true
                        xfIndex = 0
                    }
                    "xf" -> if (inCellXfs) {
                        val numFmtId = attributes?.getValue("numFmtId")?.toIntOrNull()
                        if (numFmtId != null && (numFmtId in builtInDateFormatIds || numFmtId in customDateFmtIds)) {
                            dateStyleXfIndices.add(xfIndex)
                        }
                        xfIndex++
                    }
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                if (qName.substringAfter(':') == "cellXfs") {
                    inCellXfs = false
                }
            }
        }
        try {
            newSaxParser().parse(ByteArrayInputStream(xmlBytes), handler)
        } catch (_: Exception) {
            // Styles XML is optional enhancement
        }
        return dateStyleXfIndices
    }

    private fun looksLikeExcelDateFormat(formatCode: String): Boolean {
        val cleaned = formatCode
            .replace(Regex("\"[^\"]*\""), "")
            .replace(Regex("\\[[^\\]]*\\]"), "")
        return (cleaned.contains("yy") || cleaned.contains("dd")) && cleaned.contains('m')
    }

    private fun parseWorkbookRelsXml(xmlBytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val handler = object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes?) {
                if (qName.substringAfter(':') == "Relationship") {
                    val id = attributes?.getValue("Id") ?: return
                    val target = attributes.getValue("Target") ?: return
                    val resolved = when {
                        target.startsWith("/") -> target.trimStart('/')
                        target.startsWith("xl/") -> target
                        else -> "xl/$target"
                    }
                    map[id] = resolved
                }
            }
        }
        newSaxParser().parse(ByteArrayInputStream(xmlBytes), handler)
        return map
    }

    private fun parseWorkbookSheetsXml(
        xmlBytes: ByteArray,
        relTargets: Map<String, String>
    ): List<Pair<String, String>> {
        val sheets = mutableListOf<Pair<String, String>>()
        val handler = object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes?) {
                if (qName.substringAfter(':') == "sheet") {
                    val name = attributes?.getValue("name")?.trim().orEmpty().ifBlank { "Sheet${sheets.size + 1}" }
                    val rId = attributes?.getValue("r:id")
                        ?: attributes?.getValue("id")
                    val path = rId?.let { relTargets[it] }
                    if (path != null) {
                        sheets.add(name to path)
                    }
                }
            }
        }
        newSaxParser().parse(ByteArrayInputStream(xmlBytes), handler)
        return sheets
    }

    private fun parseWorksheetXml(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        dateStyleIndices: Set<Int>
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val handler = object : DefaultHandler() {
            private var currentRowCells: MutableMap<Int, String>? = null
            private var nextColIndex = 0
            private var currentCellCol = 0
            private var currentCellType = ""
            private var currentCellStyle = -1
            private var inValue = false
            private var inInlineText = false
            private val cellText = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes?) {
                when (qName.substringAfter(':')) {
                    "row" -> {
                        currentRowCells = mutableMapOf()
                        nextColIndex = 0
                    }
                    "c" -> {
                        val ref = attributes?.getValue("r")
                        currentCellCol = if (!ref.isNullOrBlank()) {
                            columnIndexFromCellRef(ref)
                        } else {
                            nextColIndex
                        }
                        nextColIndex = currentCellCol + 1
                        currentCellType = attributes?.getValue("t").orEmpty()
                        currentCellStyle = attributes?.getValue("s")?.toIntOrNull() ?: -1
                        cellText.setLength(0)
                    }
                    "v" -> inValue = true
                    "t" -> if (currentCellType == "inlineStr") inInlineText = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inValue || inInlineText) {
                    cellText.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                when (qName.substringAfter(':')) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val raw = cellText.toString()
                        val resolved = when (currentCellType) {
                            "s" -> {
                                val idx = raw.trim().toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                            }
                            "inlineStr", "str", "b" -> raw
                            else -> {
                                val num = raw.trim().toDoubleOrNull()
                                if (num != null && currentCellStyle in dateStyleIndices) {
                                    excelSerialToIsoDateTime(num)
                                } else {
                                    raw.trim()
                                }
                            }
                        }
                        if (resolved.isNotBlank()) {
                            currentRowCells?.put(currentCellCol, resolved)
                        }
                    }
                    "row" -> {
                        val cells = currentRowCells
                        if (!cells.isNullOrEmpty()) {
                            val maxCol = cells.keys.maxOrNull() ?: 0
                            val rowList = List(maxCol + 1) { col -> cells[col].orEmpty() }
                            if (rowList.any { it.isNotBlank() }) {
                                rows.add(rowList)
                            }
                        }
                        currentRowCells = null
                    }
                }
            }
        }
        newSaxParser().parse(ByteArrayInputStream(xmlBytes), handler)
        return rows
    }

    private fun columnIndexFromCellRef(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun excelSerialToIsoDateTime(serial: Double): String {
        val days = serial.toInt()
        val fracDay = (serial - days).coerceIn(0.0, 0.999999)
        // Excel epoch: day 0 = 1899-12-30 (accounts for Excel's historical 1900 leap-year bug)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
            add(Calendar.DAY_OF_YEAR, days)
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val isoDate = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return if (fracDay > 0.0005) {
            val totalMinutes = (fracDay * 24.0 * 60.0).roundToLong().toInt()
            val hh = (totalMinutes / 60).coerceIn(0, 23)
            val mm = (totalMinutes % 60).coerceIn(0, 59)
            String.format(Locale.US, "%s %02d:%02d", isoDate, hh, mm)
        } else {
            isoDate
        }
    }

    // -------------------------------------------------------------------------
    // RFC-4180 + Semicolon/Tab-Aware CSV Parser
    // -------------------------------------------------------------------------

    private fun parseCsvRows(rawText: String): List<List<String>> {
        val text = rawText.removePrefix("\uFEFF")
        val sampleLines = text.lineSequence()
            .filter { it.isNotBlank() }
            .take(10)
            .toList()
        if (sampleLines.isEmpty()) return emptyList()
        val delimiter = detectCsvDelimiter(sampleLines)

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                }
                ch == '\r' -> {
                    // Handle CRLF or CR
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }

        return rows
    }

    private fun detectCsvDelimiter(sampleLines: List<String>): Char {
        val commas = sampleLines.sumOf { line -> line.count { it == ',' } }
        val semicolons = sampleLines.sumOf { line -> line.count { it == ';' } }
        val tabs = sampleLines.sumOf { line -> line.count { it == '\t' } }
        return when {
            tabs > commas && tabs > semicolons -> '\t'
            semicolons > commas -> ';'
            else -> ','
        }
    }

    // -------------------------------------------------------------------------
    // Smart Header Detection & Row Mapping
    // -------------------------------------------------------------------------

    private fun extractTransactionsFromSheets(
        formatLabel: String,
        fileName: String,
        sheets: List<RawSheet>,
        defaultBookName: String
    ): SpreadsheetParseResult {
        val importedRows = mutableListOf<ImportedTransactionRow>()
        val usedSheetNames = mutableListOf<String>()
        var totalSkipped = 0
        val genericSheetRegex = Regex("^sheet\\s*\\d+$", RegexOption.IGNORE_CASE)

        for (sheet in sheets) {
            val (headerRowIdx, colMap) = detectHeaderRow(sheet.rows)
            if (headerRowIdx < 0 || !colMap.hasAnyAmountColumn()) {
                continue
            }
            usedSheetNames.add(sheet.name)
            val fallbackBookForSheet = if (genericSheetRegex.matches(sheet.name.trim()) || sheet.name.isBlank()) {
                defaultBookName
            } else {
                sheet.name.trim()
            }

            for (rowIdx in (headerRowIdx + 1) until sheet.rows.size) {
                val row = sheet.rows[rowIdx]
                if (row.all { it.isBlank() } || isSummaryRow(row)) {
                    continue
                }

                val parsedForRow = mapRowToTransactions(
                    row = row,
                    colMap = colMap,
                    fallbackBookName = fallbackBookForSheet,
                    rowSequenceOffset = rowIdx
                )
                if (parsedForRow.isEmpty()) {
                    totalSkipped++
                } else {
                    importedRows.addAll(parsedForRow)
                }
            }
        }

        if (importedRows.isEmpty()) {
            return SpreadsheetParseResult.Invalid(
                "Tidak ditemukan transaksi valid di file $formatLabel. Pastikan ada baris header kolom seperti Tanggal, Kategori, Tipe (Masuk/Keluar), dan Nominal (atau kolom Pemasukan & Pengeluaran)."
            )
        }

        val detectedBooks = importedRows.map { it.bookName }.distinct()
        val detectedCategories = importedRows.map { it.categoryName to it.flowType }.distinct()
        val totalIn = importedRows.filter { it.flowType == FlowType.IN }.sumOf { it.amount }
        val totalOut = importedRows.filter { it.flowType == FlowType.OUT }.sumOf { it.amount }

        return SpreadsheetParseResult.Valid(
            SpreadsheetImportPreview(
                sourceFormat = formatLabel,
                fileName = fileName,
                sheetNames = usedSheetNames,
                detectedBooks = detectedBooks,
                detectedCategories = detectedCategories,
                transactions = importedRows,
                totalInflow = totalIn,
                totalOutflow = totalOut,
                skippedRows = totalSkipped
            )
        )
    }

    private fun detectHeaderRow(rows: List<List<String>>): Pair<Int, ColumnMap> {
        var bestIdx = -1
        var bestMap = ColumnMap()
        val maxScan = minOf(rows.size, 12)
        for (i in 0 until maxScan) {
            val candidate = mapHeaderColumns(rows[i])
            if (candidate.hasAnyAmountColumn() && candidate.score() > bestMap.score()) {
                bestIdx = i
                bestMap = candidate
            }
        }
        return bestIdx to bestMap
    }

    private fun mapHeaderColumns(headerRow: List<String>): ColumnMap {
        var dateCol = -1
        var timeCol = -1
        var bookCol = -1
        var flowTypeCol = -1
        var categoryCol = -1
        var amountCol = -1
        var inflowCol = -1
        var outflowCol = -1
        var currencyCol = -1
        var noteCol = -1

        headerRow.forEachIndexed { idx, rawHeader ->
            val h = rawHeader.trim().lowercase(Locale.US)
                .replace("_", " ")
                .replace(Regex("\\s+"), " ")
            if (h.isEmpty()) return@forEachIndexed

            when {
                dateCol < 0 && (h == "tanggal" || h == "tgl" || h == "date" || h.startsWith("tanggal ") || h.startsWith("tgl ") || h.contains("tanggal") || h == "hari") -> {
                    dateCol = idx
                }
                timeCol < 0 && (h == "waktu" || h == "jam" || h == "time" || h == "pukul") -> {
                    timeCol = idx
                }
                bookCol < 0 && (h == "buku kas" || h == "buku" || h == "book" || h == "dompet" || h == "wallet" || h == "akun" || h == "rekening" || h == "account" || h.contains("buku kas") || h.contains("sumber dana")) -> {
                    bookCol = idx
                }
                flowTypeCol < 0 && (h == "tipe" || h == "jenis" || h == "flow" || h == "arus" || h == "type" || h == "mutasi" || h == "in/out" || h == "masuk/keluar" || h == "tipe transaksi" || h == "jenis transaksi") -> {
                    flowTypeCol = idx
                }
                categoryCol < 0 && (h == "kategori" || h == "category" || h == "pos" || h.contains("kategori")) -> {
                    categoryCol = idx
                }
                inflowCol < 0 && (h == "pemasukan" || h == "uang masuk" || h == "masuk" || h == "income" || h == "debit" || h == "inflow" || h == "in" || h == "masuk (in)" || h.contains("pemasukan") || h.contains("uang masuk")) -> {
                    inflowCol = idx
                }
                outflowCol < 0 && (h == "pengeluaran" || h == "uang keluar" || h == "keluar" || h == "expense" || h == "kredit" || h == "credit" || h == "outflow" || h == "out" || h == "keluar (out)" || h.contains("pengeluaran") || h.contains("uang keluar")) -> {
                    outflowCol = idx
                }
                amountCol < 0 && (h == "nominal" || h == "jumlah" || h == "amount" || h == "nilai" || h == "total" || h == "harga" || h == "rp" || h == "rupiah" || h == "biaya" || h.contains("nominal") || h.contains("amount")) -> {
                    amountCol = idx
                }
                currencyCol < 0 && (h == "mata uang" || h == "currency" || h == "curr") -> {
                    currencyCol = idx
                }
                noteCol < 0 && (h == "catatan" || h == "keterangan" || h == "deskripsi" || h == "uraian" || h == "note" || h == "notes" || h == "memo" || h == "detail" || h == "transaksi" || h == "nama transaksi" || h == "item" || h.contains("catatan") || h.contains("keterangan")) -> {
                    noteCol = idx
                }
            }
        }

        return ColumnMap(
            dateCol = dateCol,
            timeCol = timeCol,
            bookCol = bookCol,
            flowTypeCol = flowTypeCol,
            categoryCol = categoryCol,
            amountCol = amountCol,
            inflowCol = inflowCol,
            outflowCol = outflowCol,
            currencyCol = currencyCol,
            noteCol = noteCol
        )
    }

    private fun isSummaryRow(row: List<String>): Boolean {
        val joinedFirst = row.take(4).joinToString(" ") { it.trim().lowercase(Locale.US) }
        return joinedFirst.startsWith("total") ||
            joinedFirst.startsWith("grand total") ||
            joinedFirst.startsWith("subtotal") ||
            joinedFirst.startsWith("saldo akhir") ||
            joinedFirst.startsWith("jumlah total")
    }

    private fun mapRowToTransactions(
        row: List<String>,
        colMap: ColumnMap,
        fallbackBookName: String,
        rowSequenceOffset: Int
    ): List<ImportedTransactionRow> {
        fun cell(index: Int): String = if (index in row.indices) row[index].trim() else ""

        val rawDate = cell(colMap.dateCol)
        val rawTime = cell(colMap.timeCol)
        val (txDate, occurredAt) = parseDateAndTime(rawDate, rawTime, rowSequenceOffset)

        val bookName = cell(colMap.bookCol).ifBlank { fallbackBookName }
        val currency = normalizeCurrency(cell(colMap.currencyCol))
        val rawCategory = cell(colMap.categoryCol)
        val note = cell(colMap.noteCol)

        val results = mutableListOf<ImportedTransactionRow>()

        // Mode 1: Separate Inflow & Outflow columns (e.g. Pemasukan | Pengeluaran)
        if (colMap.inflowCol >= 0 || colMap.outflowCol >= 0) {
            val inAmount = parseSignedAmount(cell(colMap.inflowCol))?.let { abs(it) } ?: 0L
            val outAmount = parseSignedAmount(cell(colMap.outflowCol))?.let { abs(it) } ?: 0L

            if (inAmount > 0L) {
                results.add(
                    ImportedTransactionRow(
                        txDate = txDate,
                        occurredAt = occurredAt,
                        bookName = bookName,
                        currency = currency,
                        flowType = FlowType.IN,
                        categoryName = rawCategory.ifBlank { "Pemasukan Lain" },
                        amount = inAmount,
                        note = note
                    )
                )
            }
            if (outAmount > 0L) {
                results.add(
                    ImportedTransactionRow(
                        txDate = txDate,
                        occurredAt = occurredAt + 1L,
                        bookName = bookName,
                        currency = currency,
                        flowType = FlowType.OUT,
                        categoryName = rawCategory.ifBlank { "Pengeluaran Lain" },
                        amount = outAmount,
                        note = note
                    )
                )
            }
            if (results.isNotEmpty()) return results
        }

        // Mode 2: Single Amount column (+ optional FlowType column or signed +/- amount)
        if (colMap.amountCol >= 0) {
            val signedAmount = parseSignedAmount(cell(colMap.amountCol)) ?: return emptyList()
            val absAmount = abs(signedAmount)
            if (absAmount <= 0L) return emptyList()

            val explicitFlow = parseFlowType(cell(colMap.flowTypeCol))
            val resolvedFlow = explicitFlow ?: if (signedAmount < 0L) {
                FlowType.OUT
            } else {
                inferFlowFromCategoryName(rawCategory)
            }

            val resolvedCategory = rawCategory.ifBlank {
                if (resolvedFlow == FlowType.IN) "Pemasukan Lain" else "Pengeluaran Lain"
            }

            results.add(
                ImportedTransactionRow(
                    txDate = txDate,
                    occurredAt = occurredAt,
                    bookName = bookName,
                    currency = currency,
                    flowType = resolvedFlow,
                    categoryName = resolvedCategory,
                    amount = absAmount,
                    note = note
                )
            )
        }

        return results
    }

    private fun parseFlowType(raw: String): String? {
        val v = raw.trim().lowercase(Locale.US)
        if (v.isEmpty()) return null
        return when {
            v == "in" || v == "+" || v == "masuk" || v == "pemasukan" || v == "income" || v == "debit" ||
                v.contains("(in)") || v.contains("uang masuk") || v.contains("pemasukan") || v.contains("income") -> FlowType.IN

            v == "out" || v == "-" || v == "keluar" || v == "pengeluaran" || v == "expense" || v == "kredit" || v == "credit" ||
                v.contains("(out)") || v.contains("uang keluar") || v.contains("pengeluaran") || v.contains("expense") -> FlowType.OUT

            else -> null
        }
    }

    private fun inferFlowFromCategoryName(categoryName: String): String {
        val c = categoryName.lowercase(Locale.US)
        return if (
            c.contains("gaji") || c.contains("salary") || c.contains("bonus") ||
            c.contains("pendapatan") || c.contains("pemasukan") || c.contains("penjualan") ||
            c.contains("freelance") || c.contains("proyek") || c.contains("dividen") ||
            c.contains("hadiah") || c.contains("transfer masuk")
        ) {
            FlowType.IN
        } else {
            FlowType.OUT
        }
    }

    private fun normalizeCurrency(raw: String): String {
        val c = raw.trim().uppercase(Locale.US)
        return when (c) {
            "IDR", "RP", "RUPIAH", "" -> "IDR"
            "USD", "$" -> "USD"
            "SGD", "S$" -> "SGD"
            "EUR", "€" -> "EUR"
            "MYR", "RM" -> "MYR"
            else -> c.take(5)
        }
    }

    fun parseSignedAmount(raw: String): Long? {
        var text = raw.trim()
        if (text.isEmpty() || text == "-" || text == "—") return null

        var isNegative = false
        if (text.startsWith("(") && text.endsWith(")")) {
            isNegative = true
            text = text.substring(1, text.length - 1).trim()
        }
        if (text.startsWith("-") || text.startsWith("−")) {
            isNegative = true
            text = text.substring(1).trim()
        } else if (text.startsWith("+")) {
            text = text.substring(1).trim()
        }

        // Remove currency symbols and spaces
        text = text
            .replace("IDR", "", ignoreCase = true)
            .replace("Rp", "", ignoreCase = true)
            .replace("RM", "", ignoreCase = true)
            .replace("S$", "", ignoreCase = true)
            .replace("$", "")
            .replace("€", "")
            .replace(" ", "")
            .trim()

        if (text.isEmpty()) return null

        // Handle scientific notation from Excel numeric cells (e.g. 1.5E6)
        if (text.contains('E', ignoreCase = true)) {
            val d = text.replace(',', '.').toDoubleOrNull() ?: return null
            val rounded = d.roundToLong()
            return if (isNegative) -abs(rounded) else rounded
        }

        val hasComma = text.contains(',')
        val hasDot = text.contains('.')

        val numericStr = when {
            hasComma && hasDot -> {
                val lastComma = text.lastIndexOf(',')
                val lastDot = text.lastIndexOf('.')
                if (lastComma > lastDot) {
                    // Indonesian: 1.250.000,50
                    text.replace(".", "").replace(",", ".")
                } else {
                    // US: 1,250,000.50
                    text.replace(",", "")
                }
            }
            hasComma -> {
                val parts = text.split(',')
                val looksLikeThousands = parts.size > 1 && parts.drop(1).all { it.length == 3 }
                if (looksLikeThousands) text.replace(",", "") else text.replace(",", ".")
            }
            hasDot -> {
                val parts = text.split('.')
                val looksLikeThousands = parts.size > 1 && parts.drop(1).all { it.length == 3 }
                if (looksLikeThousands) text.replace(".", "") else text
            }
            else -> text
        }

        val value = numericStr.toDoubleOrNull() ?: return null
        val rounded = value.roundToLong().coerceIn(-999_999_999_999L, 999_999_999_999L)
        return if (isNegative) -abs(rounded) else rounded
    }

    fun parseDateAndTime(
        rawDate: String,
        rawTime: String,
        rowOffset: Int = 0
    ): Pair<String, Long> {
        val cleaned = rawDate.trim()
        var extractedTime = rawTime.trim()

        // Split combined "2026-03-15 14:30" or "2026-03-15T14:30:00"
        val datePart = when {
            cleaned.contains('T') -> {
                val parts = cleaned.split('T', limit = 2)
                if (extractedTime.isEmpty() && parts.size > 1) extractedTime = parts[1].take(5)
                parts[0]
            }
            Regex("^\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}\\s+\\d{1,2}:\\d{2}.*").matches(cleaned) ||
                Regex("^\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4}\\s+\\d{1,2}:\\d{2}.*").matches(cleaned) -> {
                val parts = cleaned.split(Regex("\\s+"), limit = 2)
                if (extractedTime.isEmpty() && parts.size > 1) extractedTime = parts[1].take(5)
                parts[0]
            }
            else -> cleaned
        }

        val isoDate = parseFlexibleIsoDate(datePart) ?: DateUtils.todayIso()
        val baseMillis = DateUtils.isoToMillis(isoDate)
        val finalMillis = applyTimeToIsoMillis(isoDate, extractedTime, baseMillis + (rowOffset * 1000L))
        return isoDate to finalMillis
    }

    private fun parseFlexibleIsoDate(input: String): String? {
        if (input.isBlank()) return null

        // 1. Excel serial date number (e.g. 45658 or 45658.5)
        val serial = input.toDoubleOrNull()
        if (serial != null && serial >= 25000.0 && serial <= 80000.0) {
            return excelSerialToIsoDateTime(serial).take(10)
        }

        // 2. YYYY-MM-DD or YYYY/MM/DD
        Regex("^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})$").matchEntire(input)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            return validateAndFormatIso(y, mo, d)
        }

        // 3. DD/MM/YYYY, DD-MM-YYYY, DD.MM.YYYY, DD/MM/YY
        Regex("^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{2,4})$").matchEntire(input)?.let { m ->
            val p1 = m.groupValues[1].toInt()
            val p2 = m.groupValues[2].toInt()
            val rawYear = m.groupValues[3].toInt()
            val year = if (rawYear < 100) 2000 + rawYear else rawYear
            // Default to DD/MM/YYYY (Indonesian standard); if p2 > 12, treat as MM/DD/YYYY
            val (day, month) = if (p2 > 12 && p1 <= 12) p2 to p1 else p1 to p2
            return validateAndFormatIso(year, month, day)
        }

        // 4. "15 Mar 2026" or "15 Maret 2026" or "15-Mar-2026"
        Regex("^(\\d{1,2})[\\s-]+([A-Za-z]+)[\\s-]+(\\d{2,4})$").matchEntire(input)?.let { m ->
            val day = m.groupValues[1].toInt()
            val monthKey = m.groupValues[2].lowercase(Locale.US)
            val month = indonesianMonths[monthKey] ?: return null
            val rawYear = m.groupValues[3].toInt()
            val year = if (rawYear < 100) 2000 + rawYear else rawYear
            return validateAndFormatIso(year, month, day)
        }

        return null
    }

    private fun validateAndFormatIso(year: Int, month: Int, day: Int): String? {
        if (year !in 1990..2100 || month !in 1..12 || day !in 1..31) return null
        val candidate = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return if (DateUtils.isValidIsoDate(candidate)) candidate else null
    }

    private fun applyTimeToIsoMillis(isoDate: String, rawTime: String, fallbackMillis: Long): Long {
        if (rawTime.isBlank()) return fallbackMillis
        val m = Regex("^(\\d{1,2}):(\\d{2})(?::(\\d{2}))?$").matchEntire(rawTime.trim()) ?: return fallbackMillis
        val hh = m.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return fallbackMillis
        val mm = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return fallbackMillis
        val ss = m.groupValues[3].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val parts = isoDate.split("-")
        if (parts.size != 3) return fallbackMillis
        val cal = Calendar.getInstance()
        cal.set(
            parts[0].toInt(),
            parts[1].toInt() - 1,
            parts[2].toInt(),
            hh,
            mm,
            ss
        )
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Picks a sensible icon & color hex when auto-creating a category from an Excel file.
     */
    fun guessCategoryVisuals(categoryName: String, flowType: String): Pair<String, String> {
        val c = categoryName.lowercase(Locale.US)
        return when {
            (c.contains("minum") || c.contains("drink") || c.contains("beverage") || c.contains("teh") || c.contains("jus") || c.contains("boba")) &&
                !c.contains("makan") ->
                "local_drink" to "#0284C7"
            c.contains("kopi") || c.contains("kafe") || c.contains("nongkrong") || c.contains("coffee") ->
                "local_cafe" to "#B45309"
            c.contains("makan") || c.contains("food") || c.contains("resto") || c.contains("kuliner") ->
                "restaurant" to "#EA580C"
            c.contains("pakaian") || c.contains("fashion") || c.contains("baju") || c.contains("outfit") ||
                c.contains("kemeja") || c.contains("celana") || c.contains("sepatu") || c.contains("apparel") || c.contains("hijab") ->
                "checkroom" to "#DB2777"
            c.contains("perawatan") || c.contains("kosmetik") || c.contains("skincare") || c.contains("kecantikan") ||
                c.contains("salon") || c.contains("cosmetic") || c.contains("personal care") ->
                "spa" to "#E11D48"
            c.contains("elektronik") || c.contains("gadget") || c.contains("hobi") || c.contains("hobby") ||
                c.contains("gaming") || c.contains("laptop") || c.contains("handphone") ->
                "devices" to "#0891B2"
            c.contains("didik") || c.contains("sekolah") || c.contains("kursus") || c.contains("buku") ||
                c.contains("atk") || c.contains("alat tulis") || c.contains("kuliah") || c.contains("education") ->
                "school" to "#4F46E5"
            c.contains("transport") || c.contains("bensin") || c.contains("ojek") || c.contains("grab") || c.contains("parkir") || c.contains("tol") ->
                "directions_car" to "#2563EB"
            c.contains("belanja") || c.contains("shop") || c.contains("sembako") || c.contains("mart") ->
                "shopping_bag" to "#DB2777"
            c.contains("tagihan") || c.contains("listrik") || c.contains("air") || c.contains("internet") || c.contains("pulsa") || c.contains("sewa") || c.contains("kos") ->
                "receipt_long" to "#7C3AED"
            c.contains("sehat") || c.contains("obat") || c.contains("dokter") || c.contains("apotek") || c.contains("health") ->
                "medical_services" to "#0891B2"
            c.contains("gaji") || c.contains("salary") || c.contains("upah") ->
                "payments" to "#059669"
            c.contains("proyek") || c.contains("freelance") || c.contains("usaha") || c.contains("bisnis") || c.contains("jual") ->
                "work" to "#0D9488"
            c.contains("bonus") || c.contains("hadiah") || c.contains("thr") || c.contains("dividen") ->
                "card_giftcard" to "#D97706"
            c.contains("tabung") || c.contains("invest") || c.contains("saving") ->
                "savings" to "#0284C7"
            c.contains("hibur") || c.contains("nonton") || c.contains("game") || c.contains("libur") ->
                "flight" to "#7C3AED"
            flowType == FlowType.IN -> "trending_up" to "#059669"
            else -> "category" to "#64748B"
        }
    }
}
