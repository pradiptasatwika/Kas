package com.example.data.ocr

import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.util.DateUtils
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * 100% offline, pure-Kotlin Indonesian receipt & handwritten note parser.
 *
 * Designed for high accuracy across:
 * - Thermal store receipts (Indomaret, Alfamart, Superindo, SPBU, resto, kafe, apotek)
 * - Digital transfer / QRIS / e-wallet screenshots (BCA, Mandiri, BRI, DANA, OVO, GoPay)
 * - Handwritten shopping lists & paper notes ("Beras 65rb", "Telur 28k", "Parkir 5.000", "Gaji 5jt")
 */
object ReceiptOcrParser {

    private val indonesianMonths = mapOf(
        "jan" to 1, "januari" to 1, "january" to 1,
        "feb" to 2, "februari" to 2, "february" to 2, "peb" to 2,
        "mar" to 3, "maret" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "mei" to 5, "may" to 5,
        "jun" to 6, "juni" to 6, "june" to 6,
        "jul" to 7, "juli" to 7, "july" to 7,
        "agu" to 8, "agt" to 8, "agustus" to 8, "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "okt" to 10, "oktober" to 10, "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11, "nop" to 11,
        "des" to 12, "desember" to 12, "dec" to 12, "december" to 12
    )

    private val tier1TotalKeywords = listOf(
        "grand total", "total bayar", "total belanja", "total tagihan",
        "total pembayaran", "jumlah bayar", "total harga", "net total",
        "total transaksi", "amount due", "total nett", "total akhir",
        "total dibayar", "total yang harus dibayar", "harus dibayar"
    )

    private val tier2TotalKeywords = listOf(
        "total", "jumlah", "tagihan", "nominal transfer", "nominal", "grandtotal"
    )

    private val tier3PaymentKeywords = listOf(
        "qris", "debit", "transfer", "gopay", "ovo", "dana", "shopeepay",
        "bca", "mandiri", "bri", "bni", "bsi", "bayar", "payment", "lunas"
    )

    private val subtotalKeywords = listOf(
        "sub total", "subtotal", "sub-total", "harga jual", "dpp"
    )

    private val cashTenderedKeywords = listOf(
        "tunai", "cash", "uang tunai", "uang diterima", "diterima", "bayar tunai"
    )

    private val changeKeywords = listOf(
        "kembali", "kembalian", "change", "sisa"
    )

    private val nonTotalExcludeKeywords = listOf(
        "diskon", "discount", "disc ", "disc.", "potongan", "pot.", "pot harga",
        "hemat", "anda hemat", "voucher", "poin", "point", "ppn", "pajak", "tax",
        "service", "biaya layanan", "biaya admin", "ongkir", "total item",
        "total qty", "jumlah item", "total barang", "total diskon", "total hemat",
        "total potongan", "no.", "no ", "ref", "trx", "inv", "invoice", "npwp",
        "telp", "tlp", "phone", "hp ", "wa ", "kasir", "cashier", "member",
        "kartu", "card", "approval", "trace", "batch", "mid", "tid", "terminal",
        "struk"
    )

    private val inflowKeywords = listOf(
        "uang masuk", "dana masuk", "transfer masuk", "transfer diterima",
        "pembayaran diterima", "berhasil diterima", "pemasukan",
        "gaji", "payroll", "slip gaji", "take home pay", "bonus",
        "cashback", "refund", "omzet", "penjualan", "setoran masuk",
        "kredit ke rekening", "terima dari"
    )

    private val strongInflowKeywords = listOf(
        "uang masuk", "dana masuk", "transfer masuk", "transfer diterima",
        "pembayaran diterima", "berhasil diterima", "pemasukan",
        "gaji", "payroll", "slip gaji", "take home pay",
        "omzet", "setoran masuk", "kredit ke rekening", "terima dari"
    )

    private val retailCheckoutSignals = listOf(
        "total belanja", "tunai", "kembalian", "kembali", "kasir", "subtotal", "ppn"
    )

    private val summaryFillerWords = setOf(
        "rp", "idr", "total", "grand", "grandtotal", "jumlah", "tagihan", "nominal",
        "pembayaran", "bayar", "dibayar", "harus", "yang", "belanja", "harga",
        "akhir", "nett", "net", "due", "amount", "payment", "transaksi",
        "metode", "via", "non", "tunai", "cash", "lunas", "sukses", "berhasil",
        "qris", "debit", "kredit", "credit", "transfer", "gopay", "ovo", "dana",
        "shopeepay", "bca", "mandiri", "bri", "bni", "bsi", "bank", "kartu", "card"
    )

    private val merchantNoisePrefixes = listOf(
        "struk", "nota", "kwitansi", "kuitansi", "receipt", "bukti",
        "jl.", "jl ", "jalan ", "rt ", "rw ", "kec.", "kel.", "kota ",
        "kab.", "telp", "tlp", "hp:", "wa:", "npwp", "tgl", "tanggal",
        "date", "kasir", "cashier", "no.", "no:", "inv", "terima kasih",
        "thank you", "selamat datang", "welcome", "www.", "http", "@", "ig:"
    )

    private val knownBrandAliases = listOf(
        "indomarco" to "Indomaret",
        "indomaret" to "Indomaret",
        "sumber alfaria" to "Alfamart",
        "alfamart" to "Alfamart",
        "alfamidi" to "Alfamidi",
        "super indo" to "Superindo",
        "superindo" to "Superindo",
        "hypermart" to "Hypermart",
        "transmart" to "Transmart",
        "lotte" to "Lotte Mart",
        "familymart" to "FamilyMart",
        "lawson" to "Lawson",
        "pertamina" to "SPBU Pertamina",
        "shell" to "SPBU Shell",
        "kopi kenangan" to "Kopi Kenangan",
        "fore coffee" to "Fore Coffee",
        "janji jiwa" to "Janji Jiwa",
        "starbucks" to "Starbucks",
        "mixue" to "Mixue",
        "mcdonald" to "McDonald's",
        "kfc" to "KFC",
        "hokben" to "HokBen",
        "solaria" to "Solaria",
        "kimia farma" to "Apotek Kimia Farma",
        "k-24" to "Apotek K-24",
        "apotek k24" to "Apotek K-24",
        "guardian" to "Guardian",
        "watsons" to "Watsons",
        "pln" to "PLN Listrik",
        "pdam" to "PDAM",
        "indihome" to "IndiHome",
        "grabfood" to "GrabFood",
        "gofood" to "GoFood",
        "shopee" to "Shopee",
        "tokopedia" to "Tokopedia",
        "gramedia" to "Gramedia",
        "mr.diy" to "MR.DIY",
        "mr diy" to "MR.DIY"
    )

    private val outCategoryKeywords: Map<String, List<String>> = mapOf(
        "kopi" to listOf(
            "kopi", "coffee", "cafe", "kafe", "latte", "americano", "espresso",
            "cappuccino", "matcha", "boba", "mixue", "starbucks", "kenangan",
            "janji jiwa", "fore", "chatime", "haus", "nongkrong", "teh tarik"
        ),
        "makan" to listOf(
            "makan", "minum", "resto", "restoran", "warung", "warteg", "bakso",
            "mie", "mi ", "nasi", "ayam", "soto", "sate", "padang", "geprek",
            "seblak", "roti", "bakery", "kue", "gorengan", "pecel", "bubur",
            "burger", "pizza", "sushi", "ramen", "mcd", "kfc", "hokben",
            "solaria", "gofood", "grabfood", "shopeefood", "es teh", "jus",
            "air mineral", "snack", "jajanan", "sarapan", "lunch", "dinner",
            "kuliner", "kantin", "catering"
        ),
        "transport" to listOf(
            "bensin", "bbm", "pertamina", "pertalite", "pertamax", "solar", "dex",
            "spbu", "shell", "bp ", "parkir", "parking", "tol", "e-toll",
            "gojek", "goride", "gocar", "grab", "grabbike", "grabcar", "ojol",
            "maxim", "bluebird", "taksi", "taxi", "kereta", "kai", "krl",
            "mrt", "lrt", "transjakarta", "bus", "tiket", "pesawat", "bengkel",
            "servis motor", "servis mobil", "oli", "tambal ban", "cuci motor", "cuci mobil"
        ),
        "belanja" to listOf(
            "indomaret", "alfamart", "alfamidi", "superindo", "hypermart",
            "transmart", "lotte", "minimarket", "supermarket", "swalayan",
            "pasar", "beras", "telur", "minyak goreng", "gula", "sabun",
            "shampoo", "sampo", "detergen", "deterjen", "galon", "aqua", "gas",
            "lpg", "sayur", "buah", "daging", "ikan", "tempe", "tahu",
            "bumbu", "tisu", "tissue", "susu", "popok", "diapers", "shopee",
            "tokopedia", "lazada", "blibli", "mr.diy", "mr diy", "baju",
            "sepatu", "celana", "belanja"
        ),
        "tagihan" to listOf(
            "pln", "listrik", "token", "pdam", "air pam", "wifi", "internet",
            "indihome", "biznet", "firstmedia", "myrepublic", "pulsa", "paket data",
            "kuota", "telkomsel", "indosat", "xl ", "tri ", "smartfren", "by.u",
            "bpjs", "asuransi", "cicilan", "kredit", "angsuran", "sewa", "kos",
            "kost", "kontrakan", "iuran", "pajak", "pbb", "stnk", "tagihan",
            "netflix", "spotify", "youtube", "icloud", "google one", "topup"
        ),
        "kesehatan" to listOf(
            "apotek", "apotik", "kimia farma", "k-24", "k24", "guardian", "watsons",
            "obat", "vitamin", "dokter", "klinik", "rumah sakit", "rs ", "rsud",
            "puskesmas", "lab ", "laboratorium", "halodoc", "alodokter", "masker",
            "paracetamol", "antibiotik", "cek darah", "gigi", "dental", "optik"
        )
    )

    private val inCategoryKeywords: Map<String, List<String>> = mapOf(
        "gaji" to listOf("gaji", "payroll", "salary", "slip gaji", "take home pay", "tunjangan"),
        "freelance" to listOf("freelance", "proyek", "project", "jasa", "fee", "konsultasi", "desain"),
        "bonus" to listOf("bonus", "hadiah", "thr", "insentif", "komisi", "cashback", "angpao"),
        "penjualan" to listOf("penjualan", "omzet", "jualan", "order", "pesanan", "dagang", "toko", "laku")
    )

    /**
     * Groups spatial OCR lines into visual horizontal rows using bounding boxes so
     * multi-column thermal receipts ("TOTAL" on left, "45.500" on right) stay on one row.
     */
    fun clusterSpatialRows(lines: List<OcrTextLine>): List<String> {
        val clean = lines
            .map { it.copy(text = it.text.trim().replace(Regex("\\s+"), " ")) }
            .filter { it.text.isNotBlank() }
        if (clean.isEmpty()) return emptyList()

        // If bounding boxes are not populated (e.g. plain text mode), preserve order directly
        val hasBoxes = clean.any { it.bottom > it.top && it.right > it.left }
        if (!hasBoxes) {
            return clean.map { it.text }
        }

        val sorted = clean.sortedWith(compareBy<OcrTextLine> { it.centerY }.thenBy { it.left })
        val rows = mutableListOf<MutableList<OcrTextLine>>()

        for (seg in sorted) {
            val bestRow = rows.lastOrNull { row ->
                val avgY = row.map { it.centerY }.average().toFloat()
                val avgH = row.map { it.height }.average().toFloat().coerceAtLeast(10f)
                val verticalDiff = abs(seg.centerY - avgY)
                val minBottom = min(seg.bottom, row.maxOf { it.bottom })
                val maxTop = max(seg.top, row.minOf { it.top })
                val overlap = (minBottom - maxTop).coerceAtLeast(0)
                val minH = min(seg.height.toFloat(), avgH).coerceAtLeast(1f)
                verticalDiff <= max(avgH, seg.height.toFloat()) * 0.58f || (overlap / minH) >= 0.42f
            }
            if (bestRow != null) {
                bestRow.add(seg)
            } else {
                rows.add(mutableListOf(seg))
            }
        }

        return rows
            .sortedBy { row -> row.map { it.centerY }.average() }
            .map { row ->
                row.sortedBy { it.left }.joinToString("  ") { it.text }
            }
    }

    /**
     * Convenience overload for plain text lines (unit tests / fallback).
     */
    fun parsePlainText(
        rawText: String,
        inCategories: List<CategoryEntity> = emptyList(),
        outCategories: List<CategoryEntity> = emptyList(),
        usedHighContrastPass: Boolean = false
    ): ParsedReceiptResult {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { OcrTextLine(text = it) }
        return parseSpatialLines(
            spatialLines = lines,
            inCategories = inCategories,
            outCategories = outCategories,
            usedHighContrastPass = usedHighContrastPass
        )
    }

    /**
     * Full parsing pipeline from OCR spatial lines to structured multi-item & total prefill.
     */
    fun parseSpatialLines(
        spatialLines: List<OcrTextLine>,
        inCategories: List<CategoryEntity> = emptyList(),
        outCategories: List<CategoryEntity> = emptyList(),
        usedHighContrastPass: Boolean = false
    ): ParsedReceiptResult {
        val visualLines = clusterSpatialRows(spatialLines)
        val rawText = visualLines.joinToString("\n")
        if (visualLines.isEmpty()) {
            return ParsedReceiptResult(
                detectedAmount = null,
                rawText = "",
                usedHighContrastPass = usedHighContrastPass
            )
        }

        val fullLower = rawText.lowercase(Locale.ROOT)
        val detectedFlow = detectFlowType(fullLower)
        val detectedDate = extractDateIso(visualLines)

        // Pass 1: Extract scored total candidates, tendered cash, change, and itemized lines
        data class ScoredTotal(val label: String, val amount: Long, val score: Int, val lineIndex: Int)
        val scoredTotals = mutableListOf<ScoredTotal>()
        var cashTendered: Long? = null
        var changeAmount: Long? = null
        val rawParsedItems = mutableListOf<ReceiptLineItem>()
        val allNumbersFallback = mutableListOf<Pair<String, Long>>()

        var i = 0
        while (i < visualLines.size) {
            val line = visualLines[i]
            val lower = line.lowercase(Locale.ROOT)
            val amountsOnLine = extractAmountsFromLine(line)

            // Record tendered cash & change for mathematical deduction fallback
            val isChangeLine = changeKeywords.any { containsKeyword(lower, it) }
            val isCashLine = cashTenderedKeywords.any { containsKeyword(lower, it) } && !isChangeLine

            if (isChangeLine && amountsOnLine.isNotEmpty()) {
                changeAmount = amountsOnLine.last()
                i++
                continue
            }
            if (isCashLine && amountsOnLine.isNotEmpty()) {
                cashTendered = amountsOnLine.last()
                i++
                continue
            }

            val isExcludedLine = nonTotalExcludeKeywords.any { containsKeyword(lower, it) }
            val isSubtotalLine = subtotalKeywords.any { containsKeyword(lower, it) }

            val matchedTier1 = tier1TotalKeywords.firstOrNull { containsKeyword(lower, it) }
            val matchedTier2 = if (matchedTier1 == null && !isSubtotalLine && !isExcludedLine) {
                tier2TotalKeywords.firstOrNull { kw ->
                    containsKeyword(lower, kw) && isSummaryKeywordLine(line, kw, isPaymentTier = false)
                }
            } else null
            val matchedTier3 = if (matchedTier1 == null && matchedTier2 == null && !isSubtotalLine && !isExcludedLine) {
                tier3PaymentKeywords.firstOrNull { kw ->
                    containsKeyword(lower, kw) && isSummaryKeywordLine(line, kw, isPaymentTier = true)
                }
            } else null

            // Check explicit total keywords (also peek next line if keyword line has no number)
            val effectiveAmount = amountsOnLine.lastOrNull()
                ?: if (matchedTier1 != null || matchedTier2 != null || matchedTier3 != null || isSubtotalLine) {
                    visualLines.getOrNull(i + 1)?.let { nextLine ->
                        if (isStandaloneAmountLine(nextLine)) extractAmountsFromLine(nextLine).lastOrNull() else null
                    }
                } else null

            if (effectiveAmount != null && effectiveAmount > 0L) {
                when {
                    matchedTier1 != null -> {
                        scoredTotals.add(
                            ScoredTotal(
                                label = prettifyLabel(matchedTier1),
                                amount = effectiveAmount,
                                score = 100 + if (i >= visualLines.size / 2) 5 else 0,
                                lineIndex = i
                            )
                        )
                    }
                    matchedTier2 != null -> {
                        scoredTotals.add(
                            ScoredTotal(
                                label = prettifyLabel(matchedTier2),
                                amount = effectiveAmount,
                                score = 85 + if (i >= visualLines.size / 2) 5 else 0,
                                lineIndex = i
                            )
                        )
                    }
                    matchedTier3 != null -> {
                        scoredTotals.add(
                            ScoredTotal(
                                label = prettifyLabel(matchedTier3),
                                amount = effectiveAmount,
                                score = 68,
                                lineIndex = i
                            )
                        )
                    }
                    isSubtotalLine -> {
                        scoredTotals.add(
                            ScoredTotal(
                                label = "Subtotal",
                                amount = effectiveAmount,
                                score = 52,
                                lineIndex = i
                            )
                        )
                    }
                    !isExcludedLine -> {
                        // Candidate itemized product or handwritten note line
                        val itemAmount = amountsOnLine.lastOrNull()
                        if (itemAmount != null && itemAmount > 0L) {
                            val itemLabel = extractItemLabel(line)
                            if (itemLabel.isNotBlank()) {
                                rawParsedItems.add(
                                    ReceiptLineItem(
                                        id = rawParsedItems.size + 1,
                                        label = itemLabel,
                                        amount = itemAmount,
                                        selected = true
                                    )
                                )
                            } else {
                                allNumbersFallback.add("Nominal" to itemAmount)
                            }
                        }
                    }
                }
                i++
                continue
            }

            // Support two-line wrapped thermal items:
            // Line i: "AQUA BOTOL 600ML" (no price)
            // Line i+1: "2 x 3.500   7.000" or "Rp 24.000" (price/qty only)
            val nextLine = visualLines.getOrNull(i + 1)
            if (amountsOnLine.isEmpty() && nextLine != null && !isExcludedLine && !isSubtotalLine) {
                val wrappedLabel = extractWrappedCandidateLabel(line)
                val nextLower = nextLine.lowercase(Locale.ROOT)
                val nextIsSummaryOrExcluded = nonTotalExcludeKeywords.any { containsKeyword(nextLower, it) } ||
                    subtotalKeywords.any { containsKeyword(nextLower, it) } ||
                    changeKeywords.any { containsKeyword(nextLower, it) } ||
                    cashTenderedKeywords.any { containsKeyword(nextLower, it) } ||
                    tier1TotalKeywords.any { containsKeyword(nextLower, it) } ||
                    tier2TotalKeywords.any { kw -> containsKeyword(nextLower, kw) && isSummaryKeywordLine(nextLine, kw, isPaymentTier = false) }
                if (wrappedLabel.isNotBlank() && !nextIsSummaryOrExcluded && isStandaloneOrQtyPriceLine(nextLine)) {
                    val nextAmount = extractAmountsFromLine(nextLine).lastOrNull()
                    if (nextAmount != null && nextAmount > 0L) {
                        rawParsedItems.add(
                            ReceiptLineItem(
                                id = rawParsedItems.size + 1,
                                label = wrappedLabel,
                                amount = nextAmount,
                                selected = true
                            )
                        )
                        i += 2
                        continue
                    }
                }
            }

            i++
        }

        // Deduce Total = Tunai - Kembali if available!
        if (cashTendered != null && changeAmount != null && cashTendered > changeAmount) {
            val deduced = cashTendered - changeAmount
            scoredTotals.add(
                ScoredTotal(
                    label = "Tunai − Kembali",
                    amount = deduced,
                    score = 92,
                    lineIndex = visualLines.size
                )
            )
        }

        // Determine if this looks like a handwritten / multi-item list without an explicit grand total
        val hasExplicitHighConfidenceTotal = scoredTotals.any { it.score >= 80 }
        val itemsSum = rawParsedItems.sumOf { it.amount }
        val isHandwrittenListLikely = !hasExplicitHighConfidenceTotal && rawParsedItems.size >= 2 && itemsSum > 0L

        if (rawParsedItems.size >= 2 && itemsSum > 0L) {
            val sumScore = if (isHandwrittenListLikely) 94 else 60
            scoredTotals.add(
                ScoredTotal(
                    label = "Jumlah ${rawParsedItems.size} item",
                    amount = itemsSum,
                    score = sumScore,
                    lineIndex = visualLines.size + 1
                )
            )
        } else if (rawParsedItems.size == 1 && scoredTotals.isEmpty()) {
            scoredTotals.add(
                ScoredTotal(
                    label = rawParsedItems.first().label.take(22),
                    amount = rawParsedItems.first().amount,
                    score = 78,
                    lineIndex = 0
                )
            )
        }

        // Fallback: if still no scored total, pick the largest plausible currency number found
        if (scoredTotals.isEmpty()) {
            val bestFallback = (allNumbersFallback + rawParsedItems.map { it.label to it.amount })
                .filter { it.second in 500L..500_000_000L }
                .maxByOrNull { it.second }
            if (bestFallback != null) {
                scoredTotals.add(
                    ScoredTotal(
                        label = bestFallback.first.ifBlank { "Nominal terbaca" },
                        amount = bestFallback.second,
                        score = 45,
                        lineIndex = 0
                    )
                )
            }
        }

        // Build deduplicated ordered candidate chips (best score first, then prefer later line for same score)
        val sortedTotals = scoredTotals.sortedWith(
            compareByDescending<ScoredTotal> { it.score }.thenByDescending { it.lineIndex }
        )

        val candidates = linkedMapOf<Long, DetectedAmountCandidate>()
        for (st in sortedTotals) {
            if (!candidates.containsKey(st.amount)) {
                candidates[st.amount] = DetectedAmountCandidate(
                    label = st.label,
                    amount = st.amount,
                    confidence = st.score
                )
            }
        }
        // Add up to 3 extra distinct item/fallback amounts as quick-switch chips
        for ((lbl, amt) in allNumbersFallback.sortedByDescending { it.second }) {
            if (candidates.size >= 5) break
            if (!candidates.containsKey(amt) && amt >= 500L) {
                candidates[amt] = DetectedAmountCandidate(label = lbl, amount = amt, confidence = 30)
            }
        }

        val bestAmount = sortedTotals.firstOrNull()?.amount
        val merchant = extractMerchantName(visualLines, isHandwrittenListLikely)
        val suggestedNote = buildSuggestedNote(merchant, rawParsedItems, isHandwrittenListLikely)

        val targetCategories = if (detectedFlow == FlowType.IN) inCategories else outCategories
        val matchedCategory = suggestCategory(
            fullLower = fullLower,
            merchant = merchant,
            items = rawParsedItems,
            flowType = detectedFlow,
            categories = targetCategories
        )

        // Enrich every extracted item with its own flowType & independent Auto-Category match
        val enrichedItems = rawParsedItems.map { item ->
            val itemFlow = detectLineFlowType(item.label, detectedFlow)
            val catsForItem = if (itemFlow == FlowType.IN) inCategories else outCategories
            val directMatch = suggestCategory(
                fullLower = item.label.lowercase(Locale.ROOT),
                merchant = "",
                items = listOf(item),
                flowType = itemFlow,
                categories = catsForItem
            )
            val resolvedCat = directMatch
                ?: if (itemFlow == detectedFlow) matchedCategory else catsForItem.firstOrNull()
            item.copy(
                flowType = itemFlow,
                suggestedCategoryId = resolvedCat?.id,
                suggestedCategoryName = resolvedCat?.name
            )
        }

        return ParsedReceiptResult(
            detectedAmount = bestAmount,
            flowType = detectedFlow,
            detectedDateIso = detectedDate,
            merchantOrTitle = merchant,
            suggestedNote = suggestedNote,
            suggestedCategoryId = matchedCategory?.id,
            suggestedCategoryName = matchedCategory?.name,
            lineItems = enrichedItems,
            amountCandidates = candidates.values.take(5).toList(),
            visualLines = visualLines,
            rawText = rawText,
            usedHighContrastPass = usedHighContrastPass,
            isHandwrittenListLikely = isHandwrittenListLikely
        )
    }

    /**
     * Extracts all plausible monetary amounts (in Rupiah / integer currency units) from a single line.
     * Supports Indonesian thousand dots ("45.500"), commas ("45,500"), decimals (",00"/".00"),
     * shorthand ("15rb", "12,5k", "2jt"), and repairs common OCR glyph confusions (O->0, l/I->1).
     */
    fun extractAmountsFromLine(rawLine: String): List<Long> {
        if (rawLine.isBlank()) return emptyList()

        // Strip dates, times, phone numbers, and percentages before scanning money tokens
        var cleaned = rawLine
            // Remove ISO or slash/dash dates like 12/03/2026, 2026-03-12, 12.03.26
            .replace(Regex("\\b\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}\\b"), " ")
            .replace(Regex("\\b\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4}\\b"), " ")
            // Remove clock times like 14:35 or 14:35:09
            .replace(Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b"), " ")
            // Remove Indonesian phone numbers (+62..., 08..., 021-...)
            .replace(Regex("(?:\\+62|08|02\\d|03\\d)[\\d\\s\\-]{7,14}"), " ")
            // Remove percentages like 10% or 11,5%
            .replace(Regex("\\b\\d+(?:[.,]\\d+)?\\s*%"), " ")
            // Remove quantity prefixes like "2x ", "3 x ", "1 pcs"
            .replace(Regex("\\b\\d{1,3}\\s*[xX*]\\s*(?=@|\\d)"), " ")

        val results = mutableListOf<Long>()

        // 1. Match Indonesian shorthand first: e.g. "Rp 15rb", "12,5k", "2.5 jt", "50 ribu", "1,5 juta"
        val shorthandRegex = Regex(
            pattern = "(?i)(?:rp\\.?\\s*|idr\\s*)?(\\d{1,4}(?:[.,]\\d{1,2})?)\\s*(rb|ribu|k|jt|juta)\\b"
        )
        val consumedRanges = mutableListOf<IntRange>()
        for (match in shorthandRegex.findAll(cleaned)) {
            val numStr = match.groupValues[1].replace(',', '.')
            val unit = match.groupValues[2].lowercase(Locale.ROOT)
            val baseVal = numStr.toDoubleOrNull() ?: continue
            val multiplier = when (unit) {
                "jt", "juta" -> 1_000_000.0
                else -> 1_000.0
            }
            val parsed = (baseVal * multiplier).roundToLong()
            if (parsed in 100L..10_000_000_000L) {
                results.add(parsed)
                consumedRanges.add(match.range)
            }
        }

        // Mask already consumed shorthand ranges so standard regex doesn't double-parse them
        if (consumedRanges.isNotEmpty()) {
            val chars = cleaned.toCharArray()
            for (r in consumedRanges) {
                for (idx in r) {
                    if (idx in chars.indices) chars[idx] = ' '
                }
            }
            cleaned = String(chars)
        }

        // 2. Match standard & OCR-noisy currency numbers (Rp 45.500, 45.O00, 1.250.000,00, 125000)
        // Require either Rp/IDR prefix OR a numeric token with separators/digits
        val standardRegex = Regex(
            pattern = "(?i)(rp\\.?|idr)?\\s*([0-9oOlI][0-9oOlI.,]{1,14})(?:,-)?\\b"
        )
        for (match in standardRegex.findAll(cleaned)) {
            val hasCurrencyPrefix = match.groupValues[1].isNotBlank()
            val rawToken = match.groupValues[2]

            // Avoid matching pure letter words like "Ol" or "Il"
            val digitCount = rawToken.count { it.isDigit() }
            if (digitCount == 0) continue
            if (!hasCurrencyPrefix && digitCount < 3) continue
            // Reject tokens with too many OCR-corrected letters (likely a regular word)
            val letterCount = rawToken.count { it.isLetter() }
            if (letterCount > 2 || (letterCount > 0 && digitCount < 2)) continue

            // Check surrounding chars of the numeric token itself (excluding leading whitespace)
            // so we don't grab digits from an alphanumeric SKU like "AB12345"
            val tokenGroup = match.groups[2] ?: continue
            val tokenStart = tokenGroup.range.first
            val tokenEnd = tokenGroup.range.last
            if (!hasCurrencyPrefix && tokenStart > 0 && cleaned[tokenStart - 1].isLetter()) continue
            if (tokenEnd + 1 < cleaned.length && cleaned[tokenEnd + 1].isLetter()) continue

            val repaired = repairOcrDigits(rawToken)
            val parsed = parseNormalizedMoneyToken(repaired, hasCurrencyPrefix) ?: continue
            results.add(parsed)
        }

        return results
    }

    private fun repairOcrDigits(token: String): String {
        val sb = StringBuilder(token.length)
        for (ch in token) {
            when (ch) {
                'O', 'o' -> sb.append('0')
                'l', 'I' -> sb.append('1')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseNormalizedMoneyToken(raw: String, hasCurrencyPrefix: Boolean): Long? {
        val trimmed = raw.trim('.', ',')
        if (trimmed.isEmpty()) return null

        // Reject barcode/account-number-like pure long digit strings (>= 9 digits without separators)
        if (trimmed.all { it.isDigit() }) {
            if (trimmed.length >= 9) return null
            // Reject leading zero pure numbers like "00123" unless currency prefix present
            if (trimmed.startsWith("0") && !hasCurrencyPrefix) return null
            val v = trimmed.toLongOrNull() ?: return null
            // Filter out standalone years (2020..2035) when not prefixed by Rp
            if (!hasCurrencyPrefix && v in 2015L..2035L) return null
            val minAcceptable = if (hasCurrencyPrefix) 100L else 500L
            return v.takeIf { it in minAcceptable..1_000_000_000L }
        }

        // Handle decimal cents suffix: ",00" or ".00" at the end
        val withoutCents = when {
            Regex("^\\d{1,3}(?:\\.\\d{3})+,\\d{1,2}$").matches(trimmed) -> {
                // Indonesian format with decimal comma: 1.250.000,00
                trimmed.substringBeforeLast(',')
            }
            Regex("^\\d{1,3}(?:,\\d{3})+\\.\\d{1,2}$").matches(trimmed) -> {
                // US format with decimal dot: 1,250,000.00
                trimmed.substringBeforeLast('.')
            }
            Regex("^\\d+,00$").matches(trimmed) -> trimmed.substringBeforeLast(',')
            Regex("^\\d+\\.00$").matches(trimmed) -> trimmed.substringBeforeLast('.')
            else -> trimmed
        }

        // Validate Indonesian / US thousand groupings like 45.500, 1.250.000, 45,500
        val isDotThousands = Regex("^\\d{1,3}(?:\\.\\d{3})+$").matches(withoutCents)
        val isCommaThousands = Regex("^\\d{1,3}(?:,\\d{3})+$").matches(withoutCents)
        val isPureDigitsAfterStrip = withoutCents.all { it.isDigit() }

        // Sometimes OCR misreads a dot as comma in middle like "1.250,000"
        val isMixedThousands = Regex("^\\d{1,3}(?:[.,]\\d{3})+$").matches(withoutCents)

        if (!isDotThousands && !isCommaThousands && !isPureDigitsAfterStrip && !isMixedThousands) {
            return null
        }

        val digitsOnly = withoutCents.filter { it.isDigit() }
        if (digitsOnly.isEmpty() || digitsOnly.length >= 11) return null
        val value = digitsOnly.toLongOrNull() ?: return null
        val minVal = if (hasCurrencyPrefix) 100L else 500L
        return value.takeIf { it in minVal..5_000_000_000L }
    }

    private fun isStandaloneAmountLine(line: String): Boolean {
        val amounts = extractAmountsFromLine(line)
        if (amounts.isEmpty()) return false
        val alphaOnly = line.replace(Regex("(?i)\\b(rp|idr|rb|ribu|jt|juta|k)\\b"), "")
            .filter { it.isLetter() }
        return alphaOnly.length <= 2
    }

    private fun isStandaloneOrQtyPriceLine(line: String): Boolean {
        if (isStandaloneAmountLine(line)) return true
        val amounts = extractAmountsFromLine(line)
        if (amounts.isEmpty()) return false
        val stripped = line.lowercase(Locale.ROOT)
            .replace(Regex("(?i)(?:rp\\.?|idr)\\s*[0-9oOlI.,]+(?:,-)?"), " ")
            .replace(Regex("(?i)\\b\\d{1,4}(?:[.,]\\d{1,2})?\\s*(?:rb|ribu|k|jt|juta)\\b"), " ")
            .replace(Regex("\\b\\d{1,3}\\s*[xX*]\\s*@?"), " ")
            .replace(Regex("\\b(pcs|pc|pack|botol|btl|kg|gr|g|ltr|l|unit|buah|bks|sachet|qty)\\b"), " ")
            .replace(Regex("[0-9.,=@:*\\-\\s]+"), "")
        return stripped.length <= 2
    }

    private fun isSummaryKeywordLine(line: String, matchedKeyword: String, isPaymentTier: Boolean): Boolean {
        val cleanedWords = line.lowercase(Locale.ROOT)
            .replace(Regex("(?i)(?:rp\\.?\\s*|idr\\s*)?\\d{1,4}(?:[.,]\\d{1,2})?\\s*(?:rb|ribu|k|jt|juta)\\b"), " ")
            .replace(Regex("(?i)(?:rp\\.?|idr)\\s*[0-9oOlI.,]+(?:,-)?"), " ")
            .replace(Regex("\\d+"), " ")
            .split(Regex("[^a-z]+"))
            .filter { it.length >= 2 }

        val keywordWords = matchedKeyword.lowercase(Locale.ROOT)
            .split(Regex("[^a-z]+"))
            .filter { it.isNotBlank() }
            .toSet()
        val extraWords = cleanedWords.filter { w -> w !in summaryFillerWords && w !in keywordWords }

        if (isPaymentTier) {
            return extraWords.isEmpty()
        }
        if (matchedKeyword == "tagihan" || matchedKeyword == "nominal") {
            return extraWords.isEmpty()
        }
        return extraWords.isEmpty() || extraWords.all { it in setOf("item", "items", "pcs", "qty", "hari", "ini", "semua") }
    }

    private fun extractWrappedCandidateLabel(line: String): String {
        val trimmed = line.trim()
        if (trimmed.length !in 3..46) return ""
        val lower = trimmed.lowercase(Locale.ROOT)
        if (merchantNoisePrefixes.any { lower.startsWith(it) }) return ""
        if (nonTotalExcludeKeywords.any { containsKeyword(lower, it) }) return ""
        if (lower.startsWith("pt.") || lower.startsWith("pt ") || lower.startsWith("cv.") || lower.startsWith("cv ")) return ""
        if (knownBrandAliases.any { (needle, brand) -> lower == needle || lower == brand.lowercase(Locale.ROOT) }) return ""

        val clean = trimmed
            .replace(Regex("^\\d{1,2}[.)]\\s*"), "")
            .replace(Regex("[:=\\-_•*]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val letters = clean.count { it.isLetter() }
        if (letters < 3) return ""
        val letterRatio = letters.toFloat() / clean.length.coerceAtLeast(1)
        if (letterRatio < 0.45f) return ""
        return clean.take(40)
    }

    private fun extractItemLabel(line: String): String {
        // Strip price tokens from right/anywhere to get clean product/item description
        var label = line
            .replace(Regex("(?i)(?:rp\\.?\\s*|idr\\s*)?\\d{1,4}(?:[.,]\\d{1,2})?\\s*(?:rb|ribu|k|jt|juta)\\b"), " ")
            .replace(Regex("(?i)(?:rp\\.?|idr)\\s*[0-9oOlI.,]+(?:,-)?"), " ")
            .replace(Regex("\\b\\d{1,3}(?:[.,]\\d{3})+(?:[.,]\\d{2})?\\b"), " ")
            .replace(Regex("\\b\\d{4,8}\\b"), " ")
            .replace(Regex("\\b\\d{1,3}\\s*[xX*]\\s*@?\\s*\\d*[.,]?\\d*"), " ")
            .replace(Regex("[:=\\-_•*]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Remove leading bullet numbers like "1. Beras" -> "Beras"
        label = label.replace(Regex("^\\d{1,2}[.)]\\s*"), "").trim()

        // Must have at least 2 letters and not be a pure metadata/noise line
        val letters = label.count { it.isLetter() }
        if (letters < 2) return ""
        val lower = label.lowercase(Locale.ROOT)
        if (merchantNoisePrefixes.any { lower.startsWith(it) }) return ""
        if (nonTotalExcludeKeywords.any { containsKeyword(lower, it) }) return ""

        return label.take(40)
    }

    /**
     * Extracts transaction date in ISO yyyy-MM-dd from Indonesian or numeric receipt formats.
     */
    fun extractDateIso(lines: List<String>): String? {
        val joined = lines.joinToString("\n")

        // 1. YYYY-MM-DD or YYYY/MM/DD
        Regex("\\b(20\\d{2})[-/.](\\d{1,2})[-/.](\\d{1,2})\\b").find(joined)?.let { m ->
            buildValidIso(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
                ?.let { return it }
        }

        // 2. DD MMM YYYY or DD MMMM YY (e.g., "14 Mar 2026", "5 Agu 26", "09 Desember 2025")
        val monthPattern = indonesianMonths.keys.sortedByDescending { it.length }.joinToString("|")
        Regex("(?i)\\b(\\d{1,2})\\s+($monthPattern)[.,]?\\s+(20\\d{2}|\\d{2})\\b").find(joined)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return@let
            val month = indonesianMonths[m.groupValues[2].lowercase(Locale.ROOT)] ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull() ?: return@let
            val year = if (rawYear < 100) 2000 + rawYear else rawYear
            buildValidIso(year, month, day)?.let { return it }
        }

        // 3. DD/MM/YYYY or DD-MM-YYYY or DD.MM.YY
        Regex("\\b(\\d{1,2})[-/.](\\d{1,2})[-/.](20\\d{2}|\\d{2})\\b").findAll(joined).forEach { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@forEach
            val second = m.groupValues[2].toIntOrNull() ?: return@forEach
            val rawYear = m.groupValues[3].toIntOrNull() ?: return@forEach
            val year = if (rawYear < 100) 2000 + rawYear else rawYear
            // Indonesia uses DD/MM/YYYY primarily
            buildValidIso(year, second, first)?.let { return it }
            // Fallback MM/DD/YYYY if first <= 12 and second > 12
            if (first in 1..12 && second in 13..31) {
                buildValidIso(year, first, second)?.let { return it }
            }
        }

        return null
    }

    private fun buildValidIso(year: Int, month: Int, day: Int): String? {
        if (year !in 2018..2035 || month !in 1..12 || day !in 1..31) return null
        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return iso.takeIf { DateUtils.isValidIsoDate(it) }
    }

    private fun detectFlowType(fullLower: String): String {
        val hasStrongInflow = strongInflowKeywords.any { containsKeyword(fullLower, it) }
        if (hasStrongInflow) return FlowType.IN
        val hasRetailCheckout = retailCheckoutSignals.any { containsKeyword(fullLower, it) }
        if (hasRetailCheckout) return FlowType.OUT
        val hasInflow = inflowKeywords.any { containsKeyword(fullLower, it) }
        return if (hasInflow) FlowType.IN else FlowType.OUT
    }

    private fun detectLineFlowType(itemLabel: String, defaultReceiptFlow: String): String {
        val lower = itemLabel.lowercase(Locale.ROOT)
        val matchesStrongIn = strongInflowKeywords.any { containsKeyword(lower, it) } ||
            inCategoryKeywords.values.flatten().any { containsKeyword(lower, it) }
        if (matchesStrongIn) return FlowType.IN

        val matchesOut = outCategoryKeywords.values.flatten().any { containsKeyword(lower, it) } ||
            containsKeyword(lower, "beli") ||
            containsKeyword(lower, "bayar")
        if (matchesOut) return FlowType.OUT

        return defaultReceiptFlow
    }

    private fun extractMerchantName(visualLines: List<String>, isHandwrittenList: Boolean): String {
        val topText = visualLines.take(6).joinToString(" ").lowercase(Locale.ROOT)
        for ((needle, brand) in knownBrandAliases) {
            if (topText.contains(needle)) return brand
        }
        if (isHandwrittenList) return ""

        for (line in visualLines.take(5)) {
            val trimmed = line.trim()
            val lower = trimmed.lowercase(Locale.ROOT)
            if (trimmed.length !in 3..42) continue
            if (merchantNoisePrefixes.any { lower.startsWith(it) }) continue
            if (extractAmountsFromLine(trimmed).isNotEmpty()) continue
            val letterRatio = trimmed.count { it.isLetter() }.toFloat() / trimmed.length.coerceAtLeast(1)
            if (letterRatio < 0.55f) continue
            if (lower.startsWith("pt.") || lower.startsWith("pt ") || lower.startsWith("cv.") || lower.startsWith("cv ")) {
                // Keep looking for a nicer brand line right below, unless nothing else exists
                continue
            }
            return toCleanTitleCase(trimmed)
        }
        return ""
    }

    private fun buildSuggestedNote(
        merchant: String,
        items: List<ReceiptLineItem>,
        isHandwrittenList: Boolean
    ): String {
        if (isHandwrittenList && items.isNotEmpty()) {
            val preview = items.take(3).joinToString(", ") { it.label }
            return if (items.size > 3) "$preview (+${items.size - 3} item)" else preview
        }
        if (merchant.isNotBlank()) {
            return if (items.size == 1 && !merchant.equals(items.first().label, ignoreCase = true)) {
                "$merchant - ${items.first().label}".take(60)
            } else {
                merchant
            }
        }
        if (items.isNotEmpty()) {
            val preview = items.take(2).joinToString(", ") { it.label }
            return if (items.size > 2) "$preview (+${items.size - 2} item)" else preview
        }
        return ""
    }

    /**
     * Public offline auto-category detector for live updates when the user edits
     * scanned OCR text, note, or item descriptions.
     */
    fun suggestCategoryForText(
        text: String,
        flowType: String,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        if (text.isBlank() || categories.isEmpty()) return null
        return suggestCategory(
            fullLower = text.lowercase(Locale.ROOT),
            merchant = "",
            items = emptyList(),
            flowType = flowType,
            categories = categories
        )
    }

    private fun suggestCategory(
        fullLower: String,
        merchant: String,
        items: List<ReceiptLineItem>,
        flowType: String,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        if (categories.isEmpty()) return null
        val corpus = buildString {
            append(fullLower)
            append(' ')
            append(merchant.lowercase(Locale.ROOT))
            append(' ')
            items.forEach { append(it.label.lowercase(Locale.ROOT)).append(' ') }
        }

        // 1. Direct match against user's own category name tokens
        var bestCategory: CategoryEntity? = null
        var bestScore = 0
        val keywordMap = if (flowType == FlowType.IN) inCategoryKeywords else outCategoryKeywords

        for (cat in categories) {
            val catLower = cat.name.lowercase(Locale.ROOT)
            var score = 0

            // Check direct name tokens (length >= 3)
            catLower.split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 }
                .forEach { token ->
                    if (containsKeyword(corpus, token)) score += 6
                }

            // Check domain keyword dictionary matching this category's theme
            for ((bucket, words) in keywordMap) {
                if (catLower.contains(bucket)) {
                    for (w in words) {
                        if (containsKeyword(corpus, w)) {
                            score += if (w.length >= 5) 5 else 3
                        }
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestCategory = cat
            }
        }

        return if (bestScore > 0) bestCategory else null
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return false
        return if (trimmed.contains(' ') || trimmed.contains('.') || trimmed.contains('-')) {
            text.contains(trimmed)
        } else {
            Regex("\\b${Regex.escape(trimmed)}\\b").containsMatchIn(text)
        }
    }

    private fun prettifyLabel(raw: String): String {
        return raw.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }

    private fun toCleanTitleCase(raw: String): String {
        val hasMixedCase = raw.any { it.isLowerCase() } && raw.any { it.isUpperCase() }
        if (hasMixedCase) return raw
        return raw.lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .joinToString(" ") { w ->
                w.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
    }
}
