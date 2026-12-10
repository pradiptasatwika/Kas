package com.example

import com.example.data.backup.ExcelImportManager
import com.example.data.backup.SpreadsheetParseResult
import com.example.data.local.FlowType
import com.example.util.AmountExpressionEvaluator
import com.example.util.FeedbackCategory
import com.example.util.FeedbackHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CalculatorAndExcelImportTest {

    // -------------------------------------------------------------------------
    // Calculator Expression Tests
    // -------------------------------------------------------------------------

    @Test
    fun calculator_evaluatesBasicAdditionAndPrecedence() {
        val add = AmountExpressionEvaluator.evaluate("25000+20000")
        assertTrue(add.isValid)
        assertTrue(add.isExpression)
        assertEquals(45_000L, add.value)

        val precedence = AmountExpressionEvaluator.evaluate("10000+5000*2")
        assertTrue(precedence.isValid)
        assertEquals(20_000L, precedence.value)

        val parens = AmountExpressionEvaluator.evaluate("(15000+5000)×3")
        assertTrue(parens.isValid)
        assertEquals(60_000L, parens.value)

        val div = AmountExpressionEvaluator.evaluate("50000÷2")
        assertTrue(div.isValid)
        assertEquals(25_000L, div.value)
    }

    @Test
    fun calculator_handlesThousandDotsDecimalCommaAndTrailingOperator() {
        val dotted = AmountExpressionEvaluator.evaluate("25.000+20.000")
        assertTrue(dotted.isValid)
        assertEquals(45_000L, dotted.value)

        val decimal = AmountExpressionEvaluator.evaluate("2,5×10000")
        assertTrue(decimal.isValid)
        assertEquals(25_000L, decimal.value)

        val partial = AmountExpressionEvaluator.evaluate("25000+")
        assertTrue(partial.isValid)
        assertTrue(partial.hasPendingOperator)
        assertEquals(25_000L, partial.value)
    }

    @Test
    fun calculator_handlesDivisionByZeroAndNegativeResultsGracefully() {
        val divZero = AmountExpressionEvaluator.evaluate("25000/0")
        assertFalse(divZero.isValid)
        assertEquals(0L, divZero.value)
        assertNotNull(divZero.errorMessage)

        val negative = AmountExpressionEvaluator.evaluate("10000-25000")
        assertFalse(negative.isValid)
        assertEquals(0L, negative.value)
        assertNotNull(negative.errorMessage)
    }

    @Test
    fun calculator_sanitizeAndQuickDeltaHelpers() {
        assertEquals("25000×2", AmountExpressionEvaluator.sanitizeInput("25000x2"))
        assertEquals("25000-", AmountExpressionEvaluator.sanitizeInput("25000+-"))
        assertEquals("25000+10000", AmountExpressionEvaluator.appendQuickDelta("25000+", 10_000L))
        assertEquals("35000", AmountExpressionEvaluator.appendQuickDelta("25000", 10_000L))
        assertEquals("25000+20000+10000", AmountExpressionEvaluator.appendQuickDelta("25000+20000", 10_000L))
    }

    // -------------------------------------------------------------------------
    // Excel (.xlsx) & CSV (.csv) Restore Tests
    // -------------------------------------------------------------------------

    @Test
    fun csvRestore_parsesKasFloExportedCsvFormat() {
        val csv = "\uFEFF" + """
            Tanggal,Waktu,Buku Kas,Tipe,Kategori,Nominal,Mata Uang,Catatan,Lampiran
            2026-03-15,09:30,Kas Harian,Uang Masuk (IN),Gaji,5000000,IDR,"Gaji bulan Maret, bonus",
            2026-03-16,12:15,Kas Harian,Uang Keluar (OUT),Makan & Minum,45000,IDR,Nasi padang,
            2026-03-16,19:00,Tabungan,Uang Masuk (IN),Transfer Masuk,1000000,IDR,Sisihkan tabungan,
        """.trimIndent()

        val result = ExcelImportManager.parseSpreadsheetBytes(
            bytes = csv.toByteArray(Charsets.UTF_8),
            fileName = "kasflo_semua.csv"
        )
        assertTrue("Expected valid CSV parse, got: $result", result is SpreadsheetParseResult.Valid)
        val preview = (result as SpreadsheetParseResult.Valid).preview
        assertEquals("CSV (.csv)", preview.sourceFormat)
        assertEquals(3, preview.transactions.size)
        assertEquals(listOf("Kas Harian", "Tabungan"), preview.detectedBooks)
        assertEquals(6_000_000L, preview.totalInflow)
        assertEquals(45_000L, preview.totalOutflow)
        assertEquals("Gaji bulan Maret, bonus", preview.transactions[0].note)
        assertEquals("2026-03-15", preview.transactions[0].txDate)
    }

    @Test
    fun csvRestore_parsesTwoColumnSemicolonExcelCsvAndSkipsTotalRow() {
        val csv = """
            LAPORAN KAS MARET 2026
            Tanggal;Kategori;Keterangan;Pemasukan;Pengeluaran
            15/03/2026;Gaji;Gaji pokok;Rp 4.500.000;
            16/03/2026;Transportasi;Isi bensin;;Rp 75.000
            17/03/2026;Makan;Makan siang;;Rp 35.000
            Total;;;Rp 4.500.000;Rp 110.000
        """.trimIndent()

        val result = ExcelImportManager.parseSpreadsheetBytes(
            bytes = csv.toByteArray(Charsets.UTF_8),
            fileName = "laporan_user.csv",
            defaultBookName = "Kas Utama"
        )
        assertTrue("Expected valid CSV parse, got: $result", result is SpreadsheetParseResult.Valid)
        val preview = (result as SpreadsheetParseResult.Valid).preview
        assertEquals(3, preview.transactions.size)
        assertEquals(listOf("Kas Utama"), preview.detectedBooks)
        assertEquals(4_500_000L, preview.totalInflow)
        assertEquals(110_000L, preview.totalOutflow)
        assertEquals("2026-03-15", preview.transactions[0].txDate)
        assertEquals(FlowType.IN, preview.transactions[0].flowType)
        assertEquals(FlowType.OUT, preview.transactions[1].flowType)
    }

    @Test
    fun xlsxRestore_parsesRealMultiSheetWorkbookWithSharedStringsAndSerialDates() {
        val xlsxBytes = buildSyntheticXlsxBytes()
        assertTrue(ExcelImportManager.isXlsxBytes(xlsxBytes))

        val result = ExcelImportManager.parseSpreadsheetBytes(
            bytes = xlsxBytes,
            fileName = "keuangan_2026.xlsx"
        )
        assertTrue("Expected valid XLSX parse, got: $result", result is SpreadsheetParseResult.Valid)
        val preview = (result as SpreadsheetParseResult.Valid).preview
        assertEquals("Excel (.xlsx)", preview.sourceFormat)
        assertEquals(listOf("Kas Harian", "Tabungan"), preview.sheetNames)
        assertEquals(listOf("Kas Harian", "Tabungan"), preview.detectedBooks)
        assertEquals(3, preview.transactions.size)

        // Sheet 1 row 1: 46096 serial date = 2026-03-15, OUT, Makan, 45000
        val first = preview.transactions[0]
        assertEquals("2026-03-15", first.txDate)
        assertEquals("Kas Harian", first.bookName)
        assertEquals(FlowType.OUT, first.flowType)
        assertEquals("Makan & Minum", first.categoryName)
        assertEquals(45_000L, first.amount)
        assertEquals("Bakso + Es Teh", first.note)

        // Sheet 2 row 1: Tabungan sheet automatically becomes book name "Tabungan"
        val third = preview.transactions[2]
        assertEquals("Tabungan", third.bookName)
        assertEquals(FlowType.IN, third.flowType)
        assertEquals(2_000_000L, third.amount)
    }

    @Test
    fun xlsxRestore_rejectsLegacyXlsWithClearMessage() {
        val fakeXls = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(), 0x00, 0x01)
        val result = ExcelImportManager.parseSpreadsheetBytes(fakeXls, "old.xls")
        assertTrue(result is SpreadsheetParseResult.Invalid)
        assertTrue((result as SpreadsheetParseResult.Invalid).errorMessage.contains(".xlsx"))
    }

    @Test
    fun feedbackHelper_buildsValidMailtoAndGitHubIssueUrls() {
        val mailto = FeedbackHelper.buildMailtoUriString(
            category = FeedbackCategory.BUG,
            title = "Widget delay",
            message = "Saldo widget telat update",
            includeDeviceInfo = true,
            versionName = "1.2",
            versionCode = 3,
            deviceSummary = "Pixel 8 (Android 15, API 35)"
        )
        assertTrue(mailto.startsWith("mailto:${FeedbackHelper.DEVELOPER_EMAIL}?subject="))
        assertTrue(mailto.contains("Lapor%20Bug"))
        assertTrue(mailto.contains("KasFlo%20v1.2"))
        assertTrue(mailto.contains("Pixel%208"))

        val ghUrl = FeedbackHelper.buildGitHubIssueUrl(
            category = FeedbackCategory.SUGGESTION,
            title = "Target tabungan",
            message = "Tambah target bulanan",
            includeDeviceInfo = false,
            versionName = "1.2",
            versionCode = 3,
            deviceSummary = "Pixel 8"
        )
        assertTrue(ghUrl.startsWith("https://github.com/pradiptasatwika/Kas/issues/new?"))
        assertTrue(ghUrl.contains("labels=enhancement"))
        assertFalse(ghUrl.contains("Pixel%208"))

        val waUrl = FeedbackHelper.buildWhatsAppUrl(
            category = FeedbackCategory.BUG,
            title = "Crash saat impor",
            message = "Gagal buka excel",
            includeDeviceInfo = true,
            versionName = "1.2",
            versionCode = 3,
            deviceSummary = "Samsung A55"
        )
        assertTrue(waUrl.startsWith("https://wa.me/6281210154549?text="))
        assertTrue(waUrl.contains("Lapor%20Bug"))
        assertTrue(waUrl.contains("Samsung%20A55"))
    }

    private fun buildSyntheticXlsxBytes(): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            addEntry(
                "xl/workbook.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="Kas Harian" sheetId="1" r:id="rId1"/>
                    <sheet name="Tabungan" sheetId="2" r:id="rId2"/>
                  </sheets>
                </workbook>
                """.trimIndent()
            )

            addEntry(
                "xl/_rels/workbook.xml.rels",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Target="worksheets/sheet2.xml"/>
                </Relationships>
                """.trimIndent()
            )

            addEntry(
                "xl/styles.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <cellXfs count="2">
                    <xf numFmtId="0"/>
                    <xf numFmtId="14"/>
                  </cellXfs>
                </styleSheet>
                """.trimIndent()
            )

            addEntry(
                "xl/sharedStrings.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="12" uniqueCount="12">
                  <si><t>Catatan Keuangan Pribadi</t></si>
                  <si><t>Tanggal</t></si>
                  <si><t>Tipe</t></si>
                  <si><t>Kategori</t></si>
                  <si><t>Nominal</t></si>
                  <si><t>Catatan</t></si>
                  <si><t>Keluar</t></si>
                  <si><t>Makan &amp; Minum</t></si>
                  <si><t>Bakso + Es Teh</t></si>
                  <si><t>Masuk</t></si>
                  <si><t>Gaji</t></si>
                  <si><t>Setor Tabungan</t></si>
                </sst>
                """.trimIndent()
            )

            // Sheet 1: Kas Harian (Row 1 title banner, Row 2 headers, Row 3 OUT 45000, Row 4 IN 3000000)
            // Note: Excel serial 46096 = 2026-03-15
            addEntry(
                "xl/worksheets/sheet1.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                    <row r="1"><c r="A1" t="s"><v>0</v></c></row>
                    <row r="2">
                      <c r="A2" t="s"><v>1</v></c>
                      <c r="B2" t="s"><v>2</v></c>
                      <c r="C2" t="s"><v>3</v></c>
                      <c r="D2" t="s"><v>4</v></c>
                      <c r="E2" t="s"><v>5</v></c>
                    </row>
                    <row r="3">
                      <c r="A3" s="1"><v>46096</v></c>
                      <c r="B3" t="s"><v>6</v></c>
                      <c r="C3" t="s"><v>7</v></c>
                      <c r="D3"><v>45000</v></c>
                      <c r="E3" t="s"><v>8</v></c>
                    </row>
                    <row r="4">
                      <c r="A4" s="1"><v>46097</v></c>
                      <c r="B4" t="s"><v>9</v></c>
                      <c r="C4" t="s"><v>10</v></c>
                      <c r="D4"><v>3000000</v></c>
                      <c r="E4" t="inlineStr"><is><t>Gaji Maret</t></is></c>
                    </row>
                  </sheetData>
                </worksheet>
                """.trimIndent()
            )

            // Sheet 2: Tabungan
            addEntry(
                "xl/worksheets/sheet2.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                    <row r="1">
                      <c r="A1" t="s"><v>1</v></c>
                      <c r="B1" t="s"><v>2</v></c>
                      <c r="C1" t="s"><v>3</v></c>
                      <c r="D1" t="s"><v>4</v></c>
                      <c r="E1" t="s"><v>5</v></c>
                    </row>
                    <row r="2">
                      <c r="A2" s="1"><v>46097</v></c>
                      <c r="B2" t="s"><v>9</v></c>
                      <c r="C2" t="s"><v>11</v></c>
                      <c r="D2"><v>2000000</v></c>
                      <c r="E2" t="inlineStr"><is><t>Dana darurat</t></is></c>
                    </row>
                  </sheetData>
                </worksheet>
                """.trimIndent()
            )
        }
        return baos.toByteArray()
    }
}
