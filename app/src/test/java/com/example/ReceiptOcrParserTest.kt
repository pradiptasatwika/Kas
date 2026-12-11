package com.example

import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.ocr.OcrTextLine
import com.example.data.ocr.ReceiptOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptOcrParserTest {

    private val sampleOutCategories = listOf(
        CategoryEntity(id = 1, name = "Makan & Minum", flowType = FlowType.OUT, icon = "restaurant", color = "#EA580C", sortOrder = 1),
        CategoryEntity(id = 2, name = "Transportasi", flowType = FlowType.OUT, icon = "directions_car", color = "#2563EB", sortOrder = 2),
        CategoryEntity(id = 3, name = "Belanja Harian", flowType = FlowType.OUT, icon = "shopping_bag", color = "#DB2777", sortOrder = 3),
        CategoryEntity(id = 4, name = "Tagihan & Utilitas", flowType = FlowType.OUT, icon = "receipt_long", color = "#7C3AED", sortOrder = 4),
        CategoryEntity(id = 5, name = "Kopi & Nongkrong", flowType = FlowType.OUT, icon = "local_cafe", color = "#E11D48", sortOrder = 5),
        CategoryEntity(id = 6, name = "Kesehatan", flowType = FlowType.OUT, icon = "medical_services", color = "#0891B2", sortOrder = 6)
    )

    private val sampleInCategories = listOf(
        CategoryEntity(id = 10, name = "Gaji", flowType = FlowType.IN, icon = "payments", color = "#059669", sortOrder = 1),
        CategoryEntity(id = 11, name = "Penjualan", flowType = FlowType.IN, icon = "storefront", color = "#16A34A", sortOrder = 2)
    )

    @Test
    fun parsesIndomaretThermalReceiptWithSpatialColumns() {
        val spatialLines = listOf(
            OcrTextLine("PT. INDOMARCO PRISMATAMA", left = 40, top = 20, right = 420, bottom = 50),
            OcrTextLine("JL. SUDIRMAN NO 12 JAKARTA", left = 40, top = 60, right = 420, bottom = 86),
            OcrTextLine("14/03/26 19:22 KASIR: RINA", left = 40, top = 96, right = 380, bottom = 122),
            OcrTextLine("AQUA 600ML", left = 40, top = 140, right = 220, bottom = 166),
            OcrTextLine("4.500", left = 360, top = 142, right = 440, bottom = 168),
            OcrTextLine("ROTI TAWAR SARI ROTI", left = 40, top = 180, right = 270, bottom = 206),
            OcrTextLine("18.000", left = 350, top = 181, right = 440, bottom = 207),
            OcrTextLine("SUBTOTAL", left = 40, top = 230, right = 180, bottom = 256),
            OcrTextLine("22.500", left = 350, top = 232, right = 440, bottom = 258),
            OcrTextLine("TOTAL BELANJA", left = 40, top = 270, right = 220, bottom = 298),
            OcrTextLine("Rp 22.500", left = 330, top = 272, right = 440, bottom = 300),
            OcrTextLine("TUNAI", left = 40, top = 310, right = 150, bottom = 336),
            OcrTextLine("50.000", left = 350, top = 312, right = 440, bottom = 338),
            OcrTextLine("KEMBALI", left = 40, top = 350, right = 160, bottom = 376),
            OcrTextLine("27.500", left = 350, top = 352, right = 440, bottom = 378)
        )

        val result = ReceiptOcrParser.parseSpatialLines(
            spatialLines = spatialLines,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(22_500L, result.detectedAmount)
        assertEquals(FlowType.OUT, result.flowType)
        assertEquals("2026-03-14", result.detectedDateIso)
        assertEquals("Indomaret", result.merchantOrTitle)
        assertEquals(3L, result.suggestedCategoryId) // Belanja Harian
        assertFalse(result.isHandwrittenListLikely)
    }

    @Test
    fun repairsOcrTyposAndMatchesCoffeeCategory() {
        val raw = """
            KOPI KENANGAN
            18 Mar 2026 09:15
            Kopi Kenangan Mantan Regular   24.000
            Matcha Latte Large             28.O00
            Grand Total                    Rp 52.O00,-
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(52_000L, result.detectedAmount)
        assertEquals("2026-03-18", result.detectedDateIso)
        assertEquals("Kopi Kenangan", result.merchantOrTitle)
        assertEquals(5L, result.suggestedCategoryId) // Kopi & Nongkrong
    }

    @Test
    fun deducesTotalFromTunaiMinusKembaliWhenTotalLineIsFaded() {
        val raw = """
            WARUNG SOTO BETAWI
            10-04-2026
            Soto Daging         35.000
            Es Teh Manis         7.500
            TUNAI              100.000
            KEMBALI             57.500
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(42_500L, result.detectedAmount)
        assertEquals("2026-04-10", result.detectedDateIso)
        assertEquals(1L, result.suggestedCategoryId) // Makan & Minum
    }

    @Test
    fun parsesHandwrittenShoppingNoteWithIndonesianShorthand() {
        val raw = """
            1. Beras 5kg 65rb
            2. Telur 28k
            3. Minyak goreng 32.500
            4. Parkir 5rb
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(130_500L, result.detectedAmount)
        assertTrue(result.isHandwrittenListLikely)
        assertEquals(4, result.lineItems.size)
        assertEquals(3L, result.suggestedCategoryId) // Belanja Harian
        assertTrue(result.suggestedNote.contains("Beras"))
    }

    @Test
    fun detectsInflowTransferAndSalaryCategory() {
        val raw = """
            BUKTI TRANSFER DITERIMA
            25 Maret 2026
            Gaji Bulanan PT Maju Jaya
            Nominal Transfer: Rp 7.500.000,00
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(7_500_000L, result.detectedAmount)
        assertEquals(FlowType.IN, result.flowType)
        assertEquals("2026-03-25", result.detectedDateIso)
        assertEquals(10L, result.suggestedCategoryId) // Gaji
    }

    @Test
    fun ignoresPhoneNumbersAndBarcodesAndHandlesSplitRowTotal() {
        val raw = """
            SPBU PERTAMINA 34.12101
            Telp 0812-3456-7890
            REF: 8991002109876
            Pertamax 10L
            TOTAL BAYAR
            Rp 135.000
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(135_000L, result.detectedAmount)
        assertEquals("SPBU Pertamina", result.merchantOrTitle)
        assertEquals(2L, result.suggestedCategoryId) // Transportasi
    }

    @Test
    fun liveAutoCategoryMatchesEditedTextAndCustomCategories() {
        val apotekCat = ReceiptOcrParser.suggestCategoryForText(
            text = "Apotek Kimia Farma - Vitamin C 45rb",
            flowType = FlowType.OUT,
            categories = sampleOutCategories
        )
        assertEquals(6L, apotekCat?.id) // Kesehatan

        val customCats = sampleOutCategories + CategoryEntity(
            id = 99,
            name = "Hewan Peliharaan",
            flowType = FlowType.OUT,
            icon = "pets",
            color = "#0EA5E9",
            sortOrder = 9
        )
        val customMatch = ReceiptOcrParser.suggestCategoryForText(
            text = "Makanan hewan peliharaan 80rb",
            flowType = FlowType.OUT,
            categories = customCats
        )
        assertEquals(99L, customMatch?.id)
    }

    @Test
    fun parsesMultiItemShoppingReceiptWithDistinctPerItemCategories() {
        val raw = """
            PT. INDOMARCO PRISMATAMA
            10/12/2026 KASIR: BUDI
            Kopi Kenangan Botol          12.500
            Paracetamol Strip            18.000
            Beras 5kg                    68.000
            Parkir Motor                  3.000
            SUBTOTAL                    101.500
            TOTAL BELANJA               101.500
            TUNAI                       150.000
            KEMBALI                      48.500
            BONUS POIN 10
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(FlowType.OUT, result.flowType)
        assertEquals(101_500L, result.detectedAmount)
        assertEquals(4, result.lineItems.size)

        val kopi = result.lineItems[0]
        assertEquals(12_500L, kopi.amount)
        assertEquals(5L, kopi.suggestedCategoryId) // Kopi & Nongkrong

        val obat = result.lineItems[1]
        assertEquals(18_000L, obat.amount)
        assertEquals(6L, obat.suggestedCategoryId) // Kesehatan

        val beras = result.lineItems[2]
        assertEquals(68_000L, beras.amount)
        assertEquals(3L, beras.suggestedCategoryId) // Belanja Harian

        val parkir = result.lineItems[3]
        assertEquals(3_000L, parkir.amount)
        assertEquals(2L, parkir.suggestedCategoryId) // Transportasi
    }

    @Test
    fun parsesWrappedTwoLineThermalItemsAndDisambiguatesBillAndPaymentLines() {
        val raw = """
            ALFAMART SUDIRMAN
            AQUA BOTOL 600ML
            2 x 3.500   7.000
            Tagihan Listrik 200.000
            Topup GoPay 100.000
            Transfer Ibu 150.000
            TOTAL BAYAR 457.000
            QRIS 457.000
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(457_000L, result.detectedAmount)
        assertEquals(4, result.lineItems.size)
        assertTrue(result.lineItems[0].label.contains("AQUA", ignoreCase = true))
        assertEquals(7_000L, result.lineItems[0].amount)
        assertEquals(3L, result.lineItems[0].suggestedCategoryId) // Belanja Harian

        assertEquals("Tagihan Listrik", result.lineItems[1].label)
        assertEquals(200_000L, result.lineItems[1].amount)
        assertEquals(4L, result.lineItems[1].suggestedCategoryId) // Tagihan & Utilitas

        assertEquals("Topup GoPay", result.lineItems[2].label)
        assertEquals(100_000L, result.lineItems[2].amount)
        assertEquals(4L, result.lineItems[2].suggestedCategoryId) // Tagihan & Utilitas

        assertEquals("Transfer Ibu", result.lineItems[3].label)
        assertEquals(150_000L, result.lineItems[3].amount)
    }

    @Test
    fun parsesMixedInflowAndOutflowItemizedNotePerItemFlowAndCategory() {
        val raw = """
            Gaji 5jt
            Kopi 25rb
            Vitamin C 45rb
            Penjualan barang 300k
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals(4, result.lineItems.size)

        val gaji = result.lineItems[0]
        assertEquals(5_000_000L, gaji.amount)
        assertEquals(FlowType.IN, gaji.flowType)
        assertEquals(10L, gaji.suggestedCategoryId) // Gaji

        val kopi = result.lineItems[1]
        assertEquals(25_000L, kopi.amount)
        assertEquals(FlowType.OUT, kopi.flowType)
        assertEquals(5L, kopi.suggestedCategoryId) // Kopi & Nongkrong

        val vitamin = result.lineItems[2]
        assertEquals(45_000L, vitamin.amount)
        assertEquals(FlowType.OUT, vitamin.flowType)
        assertEquals(6L, vitamin.suggestedCategoryId) // Kesehatan

        val penjualan = result.lineItems[3]
        assertEquals(300_000L, penjualan.amount)
        assertEquals(FlowType.IN, penjualan.flowType)
        assertEquals(11L, penjualan.suggestedCategoryId) // Penjualan
    }

    @Test
    fun separatesFoodAndDrinksAndRecognizesNewCategoriesWithPosAbbreviations() {
        val v2OutCategories = com.example.data.local.SampleDataSeeder.defaultCategories()
            .filter { it.flowType == FlowType.OUT }
            .mapIndexed { idx, cat -> cat.copy(id = (idx + 1).toLong()) }

        fun idOf(name: String): Long = v2OutCategories.first { it.name == name }.id

        val minimarketRaw = """
            ALFAMART KEMANG
            11/12/2026 18:10
            THP 350ML               4.500
            INDM GORENG             3.500
            FWASH GARNIER 100ML    28.000
            KMJ FLANEL PRIA       129.000
            ATK PLP GEL             9.500
            CBL TYPE-C 1M          45.000
            MYK GRG 2L             36.000
            TOTAL BAYAR           255.500
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = minimarketRaw,
            inCategories = sampleInCategories,
            outCategories = v2OutCategories
        )

        assertEquals(7, result.lineItems.size)
        assertEquals(idOf("Minuman"), result.lineItems[0].suggestedCategoryId)
        assertEquals(idOf("Makanan"), result.lineItems[1].suggestedCategoryId)
        assertEquals(idOf("Perawatan Diri"), result.lineItems[2].suggestedCategoryId)
        assertEquals(idOf("Pakaian & Fashion"), result.lineItems[3].suggestedCategoryId)
        assertEquals(idOf("Pendidikan & Buku"), result.lineItems[4].suggestedCategoryId)
        assertEquals(idOf("Elektronik & Hobi"), result.lineItems[5].suggestedCategoryId)
        assertEquals(idOf("Belanja Harian"), result.lineItems[6].suggestedCategoryId)
    }

    @Test
    fun separatesRestoPosAbbreviationsIntoMakananAndMinuman() {
        val v2OutCategories = com.example.data.local.SampleDataSeeder.defaultCategories()
            .filter { it.flowType == FlowType.OUT }
            .mapIndexed { idx, cat -> cat.copy(id = (idx + 1).toLong()) }

        fun idOf(name: String): Long = v2OutCategories.first { it.name == name }.id

        val restoRaw = """
            WARUNG NUSANTARA
            NG AYM SPCL       28.000
            ES TH MANIS        6.000
            BKSO URAT         22.000
            KOPSU GULA AREN   18.000
            TOTAL             74.000
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = restoRaw,
            inCategories = sampleInCategories,
            outCategories = v2OutCategories
        )

        assertEquals(4, result.lineItems.size)
        assertEquals(idOf("Makanan"), result.lineItems[0].suggestedCategoryId)
        assertEquals(idOf("Minuman"), result.lineItems[1].suggestedCategoryId)
        assertEquals(idOf("Makanan"), result.lineItems[2].suggestedCategoryId)
        assertEquals(idOf("Minuman"), result.lineItems[3].suggestedCategoryId)
    }

    @Test
    fun matchesCustomUserCategoryNamesAcrossAllThemes() {
        val customCategories = listOf(
            CategoryEntity(id = 101, name = "Food & Dining", flowType = FlowType.OUT, icon = "restaurant", color = "#EA580C", sortOrder = 1),
            CategoryEntity(id = 102, name = "Beverages", flowType = FlowType.OUT, icon = "local_drink", color = "#0284C7", sortOrder = 2),
            CategoryEntity(id = 103, name = "Outfit Kantor", flowType = FlowType.OUT, icon = "checkroom", color = "#DB2777", sortOrder = 3),
            CategoryEntity(id = 104, name = "Buku Kuliah", flowType = FlowType.OUT, icon = "school", color = "#4F46E5", sortOrder = 4),
            CategoryEntity(id = 105, name = "Gadget", flowType = FlowType.OUT, icon = "devices", color = "#0891B2", sortOrder = 5),
            CategoryEntity(id = 106, name = "Skincare", flowType = FlowType.OUT, icon = "spa", color = "#E11D48", sortOrder = 6)
        )

        assertEquals(101L, ReceiptOcrParser.suggestCategoryForText("NS.GOR AYM 25rb", FlowType.OUT, customCategories)?.id)
        assertEquals(102L, ReceiptOcrParser.suggestCategoryForText("AMDK Le Minerale 5rb", FlowType.OUT, customCategories)?.id)
        assertEquals(103L, ReceiptOcrParser.suggestCategoryForText("Kemeja Batik 180rb", FlowType.OUT, customCategories)?.id)
        assertEquals(104L, ReceiptOcrParser.suggestCategoryForText("ATK Pulpen & HVS 35rb", FlowType.OUT, customCategories)?.id)
        assertEquals(105L, ReceiptOcrParser.suggestCategoryForText("TWS Bluetooth & CHRG 199rb", FlowType.OUT, customCategories)?.id)
        assertEquals(106L, ReceiptOcrParser.suggestCategoryForText("SUNSC SPF50 & SRM 95rb", FlowType.OUT, customCategories)?.id)
    }

    @Test
    fun extractsStoreAddressPhoneReceiptNoCashierBreakdownAndItemQuantities() {
        val raw = """
            ALFAMART SUDIRMAN 88
            Jl. Jend. Sudirman Kav. 45
            Jakarta Selatan 12930
            Telp: 021-5551234
            No. Struk: INV-20260412-0091
            12/04/2026 14:35 KASIR: SINTA
            AQUA 600ML 2 x 3.500 7.000
            SARI ROTI TAWAR
            2 pcs x 15.000 30.000
            INDOMIE GORENG   3   3.500   10.500
            SUBTOTAL 47.500
            DISKON 2.500
            PPN 4.500
            TOTAL BAYAR 49.500
            DEBIT BCA 49.500
            TOTAL ITEM: 7
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals("Alfamart", result.merchantOrTitle)
        assertEquals("Jl. Jend. Sudirman Kav. 45, Jakarta Selatan 12930", result.merchantAddress)
        assertEquals("021-5551234", result.merchantPhone)
        assertEquals("No. Struk", result.receiptNumberLabel)
        assertEquals("INV-20260412-0091", result.receiptNumber)
        assertEquals("2026-04-12", result.detectedDateIso)
        assertEquals("14:35", result.receiptTime)
        assertEquals("Kasir: Sinta", result.cashierOrParty)
        assertEquals("Debit BCA", result.paymentMethod)
        assertEquals(47_500L, result.subtotalAmount)
        assertEquals(2_500L, result.discountAmount)
        assertEquals(4_500L, result.taxAmount)
        assertEquals(49_500L, result.detectedAmount)
        assertEquals(7, result.detectedItemCount)

        assertEquals(3, result.lineItems.size)
        val aqua = result.lineItems[0]
        assertTrue(aqua.label.contains("AQUA", ignoreCase = true))
        assertEquals(2.0, aqua.quantity, 0.01)
        assertEquals(3_500L, aqua.unitPrice)
        assertEquals(7_000L, aqua.amount)

        val roti = result.lineItems[1]
        assertTrue(roti.label.contains("ROTI", ignoreCase = true))
        assertEquals(2.0, roti.quantity, 0.01)
        assertEquals("pcs", roti.unit)
        assertEquals(15_000L, roti.unitPrice)
        assertEquals(30_000L, roti.amount)

        val indomie = result.lineItems[2]
        assertTrue(indomie.label.contains("INDOMIE", ignoreCase = true))
        assertEquals(3.0, indomie.quantity, 0.01)
        assertEquals(3_500L, indomie.unitPrice)
        assertEquals(10_500L, indomie.amount)
    }

    @Test
    fun extractsCourierResiNumberAddressPhonePartyAndShippingFees() {
        val raw = """
            J&T EXPRESS CABANG DAGO
            No. Resi: JP8841209341
            Pengirim: Toko Berkah
            Alamat: Jl. Ir. H. Juanda No. 102, Bandung 40132
            WA: 0812-9876-5432
            15/04/2026 11:20
            Ongkir Reguler 22.000
            Asuransi Pengiriman 3.000
            Total Bayar 25.000
            COD
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals("J&T Express", result.merchantOrTitle)
        assertEquals("No. Resi", result.receiptNumberLabel)
        assertEquals("JP8841209341", result.receiptNumber)
        assertEquals("Pengirim: Toko Berkah", result.cashierOrParty)
        assertTrue(result.merchantAddress.contains("Juanda", ignoreCase = true))
        assertEquals("0812-9876-5432", result.merchantPhone)
        assertEquals("11:20", result.receiptTime)
        assertEquals("COD", result.paymentMethod)
        assertEquals(25_000L, result.detectedAmount)
        assertEquals(2, result.lineItems.size)
        assertEquals(22_000L, result.lineItems[0].amount)
        assertEquals(3_000L, result.lineItems[1].amount)
    }

    @Test
    fun parsesLeadingQuantityAndPreservesWordsContainingNoOrWa() {
        val raw = """
            WARUNG PAK BUDI
            2x Nasi Goreng 56.000
            3 btl Teh Pucuk 12.000
            Sewa Kost 800.000
            Celana Chino 150.000
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals("Warung Pak Budi", result.merchantOrTitle)
        assertEquals(4, result.lineItems.size)

        assertEquals("Nasi Goreng", result.lineItems[0].label)
        assertEquals(2.0, result.lineItems[0].quantity, 0.01)
        assertEquals(28_000L, result.lineItems[0].unitPrice)
        assertEquals(56_000L, result.lineItems[0].amount)

        assertEquals("Teh Pucuk", result.lineItems[1].label)
        assertEquals(3.0, result.lineItems[1].quantity, 0.01)
        assertEquals("btl", result.lineItems[1].unit)
        assertEquals(4_000L, result.lineItems[1].unitPrice)
        assertEquals(12_000L, result.lineItems[1].amount)

        assertEquals("Sewa Kost", result.lineItems[2].label)
        assertEquals(800_000L, result.lineItems[2].amount)

        assertEquals("Celana Chino", result.lineItems[3].label)
        assertEquals(150_000L, result.lineItems[3].amount)
    }

    @Test
    fun simulatesMadumaTembakauKasirPintarThermalReceipt() {
        val raw = """
            MADUMA TEMBAKAU
            jl pakel 19 laweyan
            277039620261203102837
            2026-12-03 maduma grosirsolo
            10:28:37 KSR ARI
            No.0-1233
            CAMLOK AMERICAN BLEND RED
            1 X 133.000 Rp 133.000 v
            CAMLOK Surya
            2 X 133.000 Rp 266.000 /
            GR FLAVOUR GRAPE
            1 X 135.000 Rp 135.000 v
            GR FLAVOUR TEHMANIS JAWARA
            1 X 135.000 Rp 135.000
            MIX 3 LA
            1 X 85.000 Rp 85.000
            MIX 3 SURYA
            1 X 85.000 Rp 85.000
            MIX 3 MLB RED
            1 X 85.000 Rp 85.000
            CENGKEH PAK AYEM
            2 X 36.000 Rp 72.000
            BARACK FLAVOUR MIX
            20 X 12.500 Rp 250.000
            PAPIR LA RED
            1 X 72.500 Rp 72.500
            PAPIR MARLONG
            1 X 72.500 Rp 72.500
            PAPIR RMILD HITAM
            1 X 72.500 Rp 72.500
            PAPIR SURYA
            1 X 82.500 Rp 82.500
            PAPIR PREM MILD
            1 X 117.500 Rp 117.500
            GR FLAVOUR APEL
            1 X 135.000 Rp 135.000
            Total Rp 1.798.500
            Bayar (Cash) Rp 1.798.500
            Kembali Rp 0
            Link Kritik dan Saran:
            olshopin.com/f/2588479
            Powered by Kasir Pintar
            www.kasirpintar.co.id
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = sampleOutCategories
        )

        assertEquals("Maduma Tembakau", result.merchantOrTitle)
        assertEquals("Jl Pakel 19 Laweyan", result.merchantAddress)
        assertEquals("2026-12-03", result.detectedDateIso)
        assertEquals("10:28", result.receiptTime)
        assertEquals("Kasir: Ari", result.cashierOrParty)
        assertEquals("No. Struk", result.receiptNumberLabel)
        assertEquals("0-1233", result.receiptNumber)
        assertEquals("Tunai", result.paymentMethod)
        assertEquals(1_798_500L, result.detectedAmount)
        assertEquals(1_798_500L, result.paidAmount)
        assertEquals(0L, result.changeAmount)
        assertEquals(15, result.lineItems.size)
        assertEquals(1_798_500L, result.lineItems.sumOf { it.amount })
        assertEquals(2.0, result.lineItems[1].quantity, 0.01)
        assertEquals(133_000L, result.lineItems[1].unitPrice)
        assertEquals(20.0, result.lineItems[8].quantity, 0.01)
        assertEquals(12_500L, result.lineItems[8].unitPrice)
        assertEquals(250_000L, result.lineItems[8].amount)
    }

    @Test
    fun simulatesPlatinumAbadiClothingPosReceipt() {
        val v2OutCategories = com.example.data.local.SampleDataSeeder.defaultCategories()
            .filter { it.flowType == FlowType.OUT }
            .mapIndexed { idx, cat -> cat.copy(id = (idx + 1).toLong()) }
        val fashionCatId = v2OutCategories.first { it.name == "Pakaian & Fashion" }.id

        val raw = """
            105, SOLO
            TLP. (0271) 633765
            -----------------------------------------
            CV. PLATINUM ABADI
            NO NPWP : 31.216.796.8-526.000
            -----------------------------------------
            2026-12-11 10:42 473 KASSA201
            -----------------------------------------
            PJ SKENA 8/12 BPSK     1   155500   155500
            KMJ PD 10/12          2   118000   236000
            PLASTIK CUSTOMER J    1      500      500
            -----------------------------------------
            JUMLAH ITEM : 4
            SUB TOTAL : RP.    392,000
            TOTAL BAYAR : RP.    392,000
            KEMBALI : RP.          0
            HARGA BARANG SUDAH TERMASUK PPN
            TERIMA KASIH ATAS KUNJUNGAN ANDA
        """.trimIndent()

        val result = ReceiptOcrParser.parsePlainText(
            rawText = raw,
            inCategories = sampleInCategories,
            outCategories = v2OutCategories
        )

        assertEquals("CV. Platinum Abadi", result.merchantOrTitle)
        assertEquals("105, Solo", result.merchantAddress)
        assertEquals("(0271) 633765", result.merchantPhone)
        assertEquals("2026-12-11", result.detectedDateIso)
        assertEquals("10:42", result.receiptTime)
        assertEquals("Kassa: 201", result.cashierOrParty)
        assertEquals(4, result.detectedItemCount)
        assertEquals(392_000L, result.subtotalAmount)
        assertEquals(392_000L, result.detectedAmount)
        assertEquals(0L, result.changeAmount)

        assertEquals(3, result.lineItems.size)

        val item0 = result.lineItems[0]
        assertEquals("PJ SKENA 8/12 BPSK", item0.label)
        assertEquals(1.0, item0.quantity, 0.01)
        assertEquals(155_500L, item0.unitPrice)
        assertEquals(155_500L, item0.amount)
        assertEquals(fashionCatId, item0.suggestedCategoryId)

        val item1 = result.lineItems[1]
        assertEquals("KMJ PD 10/12", item1.label)
        assertEquals(2.0, item1.quantity, 0.01)
        assertEquals(118_000L, item1.unitPrice)
        assertEquals(236_000L, item1.amount)
        assertEquals(fashionCatId, item1.suggestedCategoryId)

        val item2 = result.lineItems[2]
        assertEquals("PLASTIK CUSTOMER J", item2.label)
        assertEquals(1.0, item2.quantity, 0.01)
        assertEquals(500L, item2.unitPrice)
        assertEquals(500L, item2.amount)
    }
}
