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
        "mr diy" to "MR.DIY",
        "uniqlo" to "Uniqlo",
        "matahari" to "Matahari Dept Store",
        "ramayana" to "Ramayana",
        "sociolla" to "Sociolla",
        "erafone" to "Erafone",
        "ibox" to "iBox"
    )

    private data class WeightedKeyword(
        val phrase: String,
        val weight: Int
    )

    private data class CategoryThemeRule(
        val themeId: String,
        val categoryNameAliases: List<String>,
        val excludedCategoryTokens: List<String> = emptyList(),
        val keywords: List<WeightedKeyword>
    )

    private val posAbbreviationMap: Map<String, String> = mapOf(
        // Makanan (Warung / Resto / Minimarket POS)
        "ng" to "nasi goreng makanan",
        "nasgor" to "nasi goreng makanan",
        "ns" to "nasi",
        "nsi" to "nasi",
        "aym" to "ayam",
        "grg" to "goreng",
        "gor" to "goreng",
        "bkr" to "bakar",
        "gpr" to "geprek",
        "gprk" to "geprek",
        "bkso" to "bakso",
        "indm" to "indomie mie makanan",
        "migor" to "mie goreng makanan",
        "mgor" to "mie goreng makanan",
        "kwet" to "kwetiau",
        "mrtb" to "martabak",
        "mrab" to "martabak",
        "rnd" to "rendang",
        "pcl" to "pecel",
        "rti" to "roti",
        "snk" to "snack",
        "bskt" to "biskuit",
        "nug" to "nugget",
        "ssg" to "sosis",
        "pgst" to "pangsit",
        "slad" to "salad",
        "kntg" to "kentang goreng",
        // Minuman (Minimarket / Resto / Kafe POS)
        "amdk" to "air mineral minuman",
        "mnrl" to "air mineral minuman",
        "lemin" to "le minerale minuman",
        "thp" to "teh pucuk minuman",
        "tbtl" to "teh botol minuman",
        "esteh" to "es teh minuman",
        "kopsu" to "kopi susu minuman",
        "kps" to "kopi susu minuman",
        "kop" to "kopi minuman",
        "kpi" to "kopi minuman",
        "amer" to "americano kopi minuman",
        "capp" to "cappuccino kopi minuman",
        "capuc" to "cappuccino kopi minuman",
        "mch" to "matcha minuman",
        "uht" to "susu uht minuman",
        "ygt" to "yogurt minuman",
        "pocari" to "pocari sweat minuman",
        "floridina" to "floridina minuman",
        // Pakaian & Fashion
        "kmj" to "kemeja pakaian",
        "cln" to "celana pakaian",
        "sptu" to "sepatu pakaian",
        "spt" to "sepatu pakaian",
        "jket" to "jaket pakaian",
        "swtr" to "sweater pakaian",
        "tshrt" to "kaos baju pakaian",
        "sndl" to "sandal pakaian",
        "hjb" to "hijab pakaian",
        "krdg" to "kerudung hijab pakaian",
        "gms" to "gamis pakaian",
        "jns" to "jeans celana pakaian",
        "kki" to "kaus kaki pakaian",
        // Pendidikan, Buku & Alat Tulis
        "atk" to "alat tulis pendidikan",
        "bku" to "buku pendidikan",
        "plp" to "pulpen alat tulis",
        "pnsl" to "pensil alat tulis",
        "stbl" to "stabilo alat tulis",
        "spdl" to "spidol alat tulis",
        "hvs" to "kertas hvs alat tulis",
        "fc" to "fotokopi pendidikan",
        "mtrai" to "materai alat tulis",
        // Elektronik, Gadget & Hobi
        "cbl" to "kabel elektronik",
        "kbl" to "kabel elektronik",
        "chrg" to "charger elektronik",
        "adp" to "adaptor charger elektronik",
        "tws" to "earphone tws elektronik",
        "hf" to "headset earphone elektronik",
        "pb" to "powerbank elektronik",
        "fd" to "flashdisk elektronik",
        "mmc" to "memory card elektronik",
        "btr" to "baterai elektronik",
        "kbd" to "keyboard elektronik",
        "mse" to "mouse elektronik",
        // Perawatan Diri & Kosmetik
        "fw" to "facial wash skincare",
        "fwash" to "facial wash skincare",
        "sfw" to "sabun wajah skincare",
        "shmp" to "shampoo perawatan",
        "cond" to "conditioner perawatan",
        "deod" to "deodoran perawatan",
        "deo" to "deodoran perawatan",
        "sunsc" to "sunscreen skincare",
        "spf" to "sunscreen skincare",
        "lipt" to "liptint kosmetik",
        "lpstk" to "lipstik kosmetik",
        "bdk" to "bedak kosmetik",
        "prf" to "parfum kosmetik",
        "edp" to "parfum kosmetik",
        "skcr" to "skincare kosmetik",
        "srm" to "serum skincare",
        "tnr" to "toner skincare",
        "ltn" to "body lotion perawatan",
        // Transportasi & Umum POS
        "pkir" to "parkir transportasi",
        "prk" to "parkir transportasi",
        "bnsn" to "bensin transportasi"
    )

    private fun kw(phrase: String, weight: Int = if (phrase.length >= 5) 6 else 4) =
        WeightedKeyword(phrase, weight)

    private val outCategoryRules: List<CategoryThemeRule> = listOf(
        CategoryThemeRule(
            themeId = "kopi",
            categoryNameAliases = listOf("kopi", "kafe", "cafe", "nongkrong", "coffee", "ngopi"),
            keywords = listOf(
                kw("kopi kenangan", 10), kw("fore coffee", 10), kw("janji jiwa", 10),
                kw("starbucks", 10), kw("mixue", 8), kw("chatime", 8), kw("haus", 6),
                kw("americano", 8), kw("cappuccino", 8), kw("espresso", 8), kw("latte", 7),
                kw("kopi susu", 9), kw("kopi", 8), kw("coffee", 8), kw("cafe", 7), kw("kafe", 7),
                kw("matcha", 6), kw("boba", 6), kw("nongkrong", 6), kw("teh tarik", 6)
            )
        ),
        CategoryThemeRule(
            themeId = "minuman",
            categoryNameAliases = listOf("minuman", "minum", "drink", "drinks", "beverage", "beverages", "teh", "jus", "boba"),
            excludedCategoryTokens = listOf("makan", "kopi", "kafe", "cafe", "nongkrong"),
            keywords = listOf(
                kw("air mineral", 9), kw("le minerale", 9), kw("aqua", 8), kw("ades", 7),
                kw("cleo", 7), kw("pristine", 7), kw("vit ", 6), kw("club ", 6),
                kw("es teh", 9), kw("teh botol", 9), kw("teh pucuk", 9), kw("pucuk harum", 9),
                kw("frestea", 8), kw("fruit tea", 8), kw("sosro", 8), kw("ichitan", 8),
                kw("coca cola", 8), kw("coke", 7), kw("sprite", 8), kw("fanta", 8), kw("pepsi", 8),
                kw("pocari", 9), kw("mizone", 8), kw("isoplus", 8), kw("hydro coco", 8),
                kw("floridina", 8), kw("buavita", 8), kw("pulpy", 8), kw("good day", 8), kw("golda", 8),
                kw("ultra milk", 8), kw("susu uht", 8), kw("bear brand", 8), kw("yakult", 8), kw("cimory", 7),
                kw("yogurt", 7), kw("jus", 7), kw("juice", 7), kw("boba", 8), kw("matcha", 7),
                kw("kopi kenangan", 9), kw("fore coffee", 9), kw("janji jiwa", 9), kw("starbucks", 9),
                kw("mixue", 8), kw("chatime", 8), kw("kopi susu", 9), kw("kopi", 7), kw("coffee", 7),
                kw("latte", 7), kw("americano", 8), kw("cappuccino", 8), kw("espresso", 8),
                kw("es jeruk", 9), kw("es campur", 8), kw("es kelapa", 8), kw("minuman", 8), kw("minum", 6),
                kw("teh manis", 8), kw("teh tawar", 8), kw("lemon tea", 8), kw("thai tea", 8),
                kw("sirup", 6), kw("susu kotak", 8)
            )
        ),
        CategoryThemeRule(
            themeId = "makanan",
            categoryNameAliases = listOf("makanan", "makan", "food", "dining", "resto", "kuliner", "sarapan", "lunch", "dinner", "lauk"),
            keywords = listOf(
                kw("nasi goreng", 9), kw("nasi uduk", 9), kw("nasi padang", 9), kw("nasi rames", 9),
                kw("nasi", 7), kw("ayam goreng", 9), kw("ayam geprek", 9), kw("ayam bakar", 9),
                kw("ayam", 7), kw("bebek", 7), kw("ikan bakar", 8), kw("lele", 7),
                kw("bakso", 9), kw("soto", 9), kw("sate", 9), kw("rawon", 9), kw("rendang", 8),
                kw("gado gado", 9), kw("pecel", 8), kw("seblak", 8), kw("martabak", 9),
                kw("kwetiau", 8), kw("bihun", 8), kw("mie goreng", 9), kw("mie ayam", 9),
                kw("indomie", 8), kw("pop mie", 8), kw("mie sedaap", 8), kw("mie", 7), kw("mi ", 6),
                kw("bubur", 8), kw("siomay", 8), kw("batagor", 8), kw("pempek", 8),
                kw("roti tawar", 7), kw("sari roti", 7), kw("roti", 6), kw("bakery", 7), kw("kue", 6), kw("donat", 7),
                kw("burger", 8), kw("pizza", 8), kw("sushi", 8), kw("ramen", 8), kw("udon", 8), kw("bento", 8),
                kw("mcd", 8), kw("mcdonald", 8), kw("kfc", 8), kw("hokben", 8), kw("solaria", 8),
                kw("yoshinoya", 8), kw("richese", 8), kw("marugame", 8), kw("gofood", 7), kw("grabfood", 7), kw("shopeefood", 7),
                kw("warung", 7), kw("warteg", 8), kw("resto", 7), kw("restoran", 8), kw("kantin", 7), kw("catering", 7),
                kw("gorengan", 8), kw("lumpia", 7), kw("nugget", 7), kw("sosis", 7),
                kw("snack", 6), kw("biskuit", 6), kw("chitato", 7), kw("oreo", 6), kw("kerupuk", 6),
                kw("sarapan", 7), kw("makan siang", 8), kw("makan malam", 8), kw("makan", 7), kw("kuliner", 7),
                kw("geprek", 8), kw("padang", 7), kw("lalapan", 8)
            )
        ),
        CategoryThemeRule(
            themeId = "pakaian",
            categoryNameAliases = listOf("pakaian", "fashion", "baju", "outfit", "apparel", "busana", "sandang", "clothing", "sepatu"),
            keywords = listOf(
                kw("kemeja", 10), kw("kaos", 10), kw("t-shirt", 10), kw("tshirt", 10), kw("celana", 10),
                kw("jeans", 10), kw("chino", 9), kw("rok", 8), kw("dress", 9), kw("gamis", 10),
                kw("jaket", 10), kw("hoodie", 10), kw("sweater", 10), kw("cardigan", 9), kw("blazer", 9),
                kw("hijab", 10), kw("jilbab", 10), kw("kerudung", 10), kw("pashmina", 9),
                kw("sepatu", 10), kw("sneakers", 10), kw("sandal", 9), kw("kaus kaki", 10), kw("kaos kaki", 10),
                kw("topi", 8), kw("ikat pinggang", 9), kw("gesper", 8), kw("tas selempang", 8), kw("ransel", 8),
                kw("dompet", 7), kw("baju", 10), kw("pakaian", 10), kw("fashion", 10), kw("outfit", 10),
                kw("uniqlo", 9), kw("zara", 9), kw("h&m", 9), kw("matahari", 7), kw("erigo", 9),
                kw("batik", 9), kw("piyama", 9), kw("daster", 9), kw("underwear", 9), kw("singlet", 9)
            )
        ),
        CategoryThemeRule(
            themeId = "pendidikan",
            categoryNameAliases = listOf("pendidikan", "buku", "atk", "alat tulis", "sekolah", "kuliah", "kursus", "edukasi", "education", "stationery"),
            keywords = listOf(
                kw("alat tulis", 10), kw("atk", 10), kw("buku tulis", 10), kw("buku catatan", 10),
                kw("buku", 9), kw("novel", 9), kw("komik", 8), kw("kamus", 9), kw("ensiklopedia", 9),
                kw("pulpen", 10), kw("bolpoin", 10), kw("pensil", 10), kw("penghapus", 9),
                kw("penggaris", 9), kw("rautan", 9), kw("spidol", 9), kw("stabilo", 9), kw("correction tape", 9),
                kw("tipe-x", 9), kw("tip ex", 9), kw("kertas hvs", 10), kw("hvs", 8),
                kw("map", 7), kw("binder", 9), kw("ordner", 9), kw("stapler", 9), kw("isi staples", 9),
                kw("lakban", 7), kw("lem kertas", 8), kw("gunting", 6), kw("materai", 8),
                kw("fotokopi", 9), kw("fotocopy", 9), kw("print", 7), kw("jilid", 8),
                kw("gramedia", 9), kw("kursus", 10), kw("bimbel", 10), kw("les ", 8),
                kw("seminar", 9), kw("workshop", 9), kw("ukt", 10), kw("spp", 10), kw("uang sekolah", 10),
                kw("kuliah", 9), kw("kampus", 8), kw("pendidikan", 10), kw("sekolah", 8), kw("ujian", 8)
            )
        ),
        CategoryThemeRule(
            themeId = "elektronik",
            categoryNameAliases = listOf("elektronik", "gadget", "hobi", "hobby", "komputer", "laptop", "gaming", "tech", "kamera", "mainan"),
            keywords = listOf(
                kw("kabel data", 10), kw("type-c", 9), kw("type c", 9), kw("usb", 9), kw("kabel", 8),
                kw("charger", 10), kw("adaptor", 9), kw("powerbank", 10), kw("earphone", 10),
                kw("headset", 10), kw("headphone", 10), kw("tws", 10), kw("speaker", 9),
                kw("mouse", 10), kw("keyboard", 10), kw("webcam", 10), kw("monitor", 9),
                kw("laptop", 10), kw("handphone", 10), kw("smartphone", 10), kw("tablet", 9),
                kw("casing", 8), kw("tempered glass", 10), kw("anti gores", 9),
                kw("flashdisk", 10), kw("ssd", 10), kw("harddisk", 10), kw("memory card", 10), kw("microsd", 10),
                kw("baterai", 8), kw("stop kontak", 8), kw("lampu led", 8), kw("bohlam", 8),
                kw("erafone", 9), kw("ibox", 9), kw("elektronik", 10), kw("gadget", 10),
                kw("kamera", 9), kw("lensa", 9), kw("tripod", 9), kw("game", 8), kw("steam", 9),
                kw("playstation", 9), kw("nintendo", 9), kw("voucher game", 9), kw("topup game", 9),
                kw("hobi", 9), kw("lego", 9), kw("gunpla", 9), kw("figure", 8), kw("pancing", 8)
            )
        ),
        CategoryThemeRule(
            themeId = "perawatan",
            categoryNameAliases = listOf("perawatan", "kosmetik", "skincare", "kecantikan", "personal care", "beauty", "grooming", "salon", "barber"),
            keywords = listOf(
                kw("facial wash", 10), kw("sabun muka", 10), kw("sabun wajah", 10), kw("cleanser", 10),
                kw("micellar", 10), kw("sunscreen", 10), kw("sunblock", 10), kw("moisturizer", 10),
                kw("pelembab", 9), kw("serum", 9), kw("toner", 9), kw("essence", 9), kw("masker wajah", 10),
                kw("sheet mask", 10), kw("skincare", 10), kw("lipstik", 10), kw("lipstick", 10),
                kw("liptint", 10), kw("lip balm", 10), kw("bedak", 10), kw("cushion", 10), kw("foundation", 10),
                kw("concealer", 10), kw("mascara", 10), kw("eyeliner", 10), kw("pensil alis", 10), kw("blush", 9),
                kw("parfum", 9), kw("eau de parfum", 10), kw("cologne", 9), kw("body mist", 9),
                kw("deodoran", 9), kw("deodorant", 9), kw("roll on", 9), kw("handbody", 9), kw("body lotion", 9),
                kw("lotion", 8), kw("shampoo", 9), kw("sampo", 9), kw("conditioner", 9), kw("hair tonic", 9),
                kw("pomade", 9), kw("sabun mandi", 8), kw("body wash", 8), kw("scrub", 9), kw("lulur", 9),
                kw("pasta gigi", 7), kw("odol", 7), kw("sikat gigi", 7), kw("kapas", 7), kw("cotton bud", 7),
                kw("salon", 9), kw("potong rambut", 10), kw("cukur", 9), kw("barber", 9), kw("creambath", 10),
                kw("manicure", 10), kw("sociolla", 9), kw("wardah", 9), kw("emin", 8), kw("skintific", 10),
                kw("somethinc", 10), kw("avoskin", 10), kw("scarlett", 9), kw("garnier", 9), kw("kahf", 9),
                kw("nivea", 8), kw("ponds", 9), kw("vaseline", 8), kw("biore", 8), kw("kosmetik", 10), kw("perawatan", 9)
            )
        ),
        CategoryThemeRule(
            themeId = "transport",
            categoryNameAliases = listOf("transport", "transportasi", "kendaraan", "ojol", "bensin", "travel", "commute"),
            keywords = listOf(
                kw("pertamina", 9), kw("pertalite", 9), kw("pertamax", 9), kw("bensin", 9), kw("bbm", 9),
                kw("solar", 8), kw("spbu", 9), kw("shell", 8), kw("parkir", 8), kw("parking", 8),
                kw("tol", 7), kw("e-toll", 9), kw("gojek", 8), kw("goride", 9), kw("gocar", 9),
                kw("grab", 8), kw("grabbike", 9), kw("grabcar", 9), kw("ojol", 8), kw("maxim", 8),
                kw("bluebird", 9), kw("taksi", 8), kw("taxi", 8), kw("kereta", 8), kw("kai", 7),
                kw("krl", 8), kw("mrt", 8), kw("lrt", 8), kw("transjakarta", 9), kw("bus", 6),
                kw("tiket", 6), kw("pesawat", 8), kw("bengkel", 9), kw("servis motor", 9),
                kw("servis mobil", 9), kw("oli", 6), kw("tambal ban", 9), kw("cuci motor", 9), kw("cuci mobil", 9)
            )
        ),
        CategoryThemeRule(
            themeId = "belanja",
            categoryNameAliases = listOf("belanja", "harian", "sembako", "supermarket", "minimarket", "mart", "grocery", "groceries", "kebutuhan"),
            keywords = listOf(
                kw("minyak goreng", 10), kw("beras", 9), kw("telur", 8), kw("gula", 7), kw("tepung", 8),
                kw("garam", 7), kw("kecap", 7), kw("saos", 6), kw("saus", 6), kw("bumbu", 7),
                kw("detergen", 8), kw("deterjen", 8), kw("pewangi pakaian", 8), kw("pel lantai", 8),
                kw("cuci piring", 8), kw("sunlight", 8), kw("rinso", 8), kw("molto", 8),
                kw("galon", 8), kw("gas", 6), kw("lpg", 8), kw("sayur", 7), kw("buah", 6),
                kw("daging", 6), kw("tempe", 7), kw("tahu", 7), kw("tisu", 6), kw("tissue", 6),
                kw("popok", 8), kw("diapers", 8), kw("sembako", 9), kw("supermarket", 7),
                kw("minimarket", 6), kw("swalayan", 7), kw("pasar", 6), kw("belanja", 7),
                // Fallback weights for toiletries / clothes / drinks only when user lacks specific categories
                kw("aqua", 4), kw("susu", 4), kw("sabun", 3), kw("shampoo", 3), kw("sampo", 3),
                kw("baju", 2), kw("celana", 2), kw("sepatu", 2),
                // Store names intentionally carry light fallback weight so item keywords win over merchant header
                kw("indomaret", 2), kw("alfamart", 2), kw("alfamidi", 2), kw("superindo", 3),
                kw("hypermart", 3), kw("transmart", 3), kw("lotte", 3),
                kw("shopee", 2), kw("tokopedia", 2), kw("lazada", 2), kw("blibli", 2), kw("mr.diy", 3), kw("mr diy", 3)
            )
        ),
        CategoryThemeRule(
            themeId = "tagihan",
            categoryNameAliases = listOf("tagihan", "utilitas", "listrik", "internet", "pulsa", "cicilan", "bills", "utilities"),
            keywords = listOf(
                kw("pln", 9), kw("listrik", 9), kw("token", 8), kw("pdam", 9), kw("air pam", 9),
                kw("wifi", 8), kw("internet", 8), kw("indihome", 9), kw("biznet", 9), kw("firstmedia", 9),
                kw("myrepublic", 9), kw("pulsa", 9), kw("paket data", 9), kw("kuota", 8),
                kw("telkomsel", 8), kw("indosat", 8), kw("xl ", 6), kw("tri ", 5), kw("smartfren", 8), kw("by.u", 8),
                kw("bpjs", 9), kw("asuransi", 8), kw("cicilan", 9), kw("angsuran", 9), kw("kredit", 7),
                kw("sewa", 7), kw("kos", 6), kw("kost", 7), kw("kontrakan", 8), kw("iuran", 7),
                kw("pajak", 7), kw("pbb", 8), kw("stnk", 8), kw("tagihan", 8),
                kw("netflix", 8), kw("spotify", 8), kw("youtube", 7), kw("icloud", 8), kw("google one", 8),
                kw("topup", 7), kw("gopay", 6), kw("ovo", 6), kw("dana", 6)
            )
        ),
        CategoryThemeRule(
            themeId = "kesehatan",
            categoryNameAliases = listOf("kesehatan", "sehat", "obat", "apotek", "medis", "health", "medical"),
            keywords = listOf(
                kw("apotek", 9), kw("apotik", 9), kw("kimia farma", 9), kw("k-24", 9), kw("k24", 9),
                kw("obat", 9), kw("vitamin", 9), kw("paracetamol", 9), kw("antibiotik", 9),
                kw("dokter", 9), kw("klinik", 9), kw("rumah sakit", 9), kw("rs ", 7), kw("rsud", 9),
                kw("puskesmas", 9), kw("lab ", 7), kw("laboratorium", 9), kw("halodoc", 9), kw("alodokter", 9),
                kw("cek darah", 9), kw("dental", 8), kw("gigi", 6), kw("optik", 8), kw("kacamata", 8),
                kw("handsanitizer", 8), kw("betadine", 9), kw("tolak angin", 9), kw("panadol", 9),
                kw("guardian", 5), kw("watsons", 4), kw("masker", 5)
            )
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
        val normalized = expandPosAbbreviations(itemLabel.lowercase(Locale.ROOT))
        val matchesStrongIn = strongInflowKeywords.any { containsKeyword(normalized, it) } ||
            inCategoryKeywords.values.flatten().any { containsKeyword(normalized, it) }
        if (matchesStrongIn) return FlowType.IN

        val matchesOut = outCategoryRules.any { rule ->
            rule.keywords.any { kw -> containsKeyword(normalized, kw.phrase) }
        } || containsKeyword(normalized, "beli") || containsKeyword(normalized, "bayar")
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

    /**
     * Expands common Indonesian minimarket & restaurant POS receipt abbreviations
     * while preserving the original text so both exact tokens and expanded meanings score cleanly.
     */
    fun expandPosAbbreviations(text: String): String {
        if (text.isBlank()) return ""
        val lower = text.lowercase(Locale.ROOT)
        val extraTokens = mutableListOf<String>()

        // Multi-character / slash / dot patterns seen on POS thermal slips
        if (Regex("\\bn[.\\s]?gor\\b").containsMatchIn(lower) || Regex("\\bns[.\\s]?gr\\b").containsMatchIn(lower)) {
            extraTokens.add("nasi goreng makanan")
        }
        if (Regex("\\bt[.\\s]?btl\\b").containsMatchIn(lower) || Regex("\\bt[.\\s]?pucuk\\b").containsMatchIn(lower)) {
            extraTokens.add("teh botol teh pucuk minuman")
        }
        if (Regex("\\bes[.\\s]?th\\b").containsMatchIn(lower) || Regex("\\be[.\\s]?teh\\b").containsMatchIn(lower)) {
            extraTokens.add("es teh minuman")
        }
        if (Regex("\\bf[.\\s]?wash\\b").containsMatchIn(lower)) {
            extraTokens.add("facial wash skincare")
        }
        if (Regex("\\bmyk[.\\s]?grg\\b").containsMatchIn(lower) || Regex("\\bmnyk[.\\s]?g(?:rg|or)\\b").containsMatchIn(lower)) {
            extraTokens.add("minyak goreng belanja")
        }

        val words = lower.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        for (w in words) {
            posAbbreviationMap[w]?.let { expanded ->
                extraTokens.add(expanded)
            }
        }
        return if (extraTokens.isEmpty()) lower else "$lower ${extraTokens.joinToString(" ")}"
    }

    private fun suggestCategory(
        fullLower: String,
        merchant: String,
        items: List<ReceiptLineItem>,
        flowType: String,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        if (categories.isEmpty()) return null

        val itemRawCorpus = buildString {
            if (items.isNotEmpty()) {
                items.forEach { append(it.label.lowercase(Locale.ROOT)).append(' ') }
            } else {
                append(fullLower)
            }
        }
        val expandedItemCorpus = expandPosAbbreviations(itemRawCorpus)
        val expandedFullCorpus = expandPosAbbreviations(
            buildString {
                append(fullLower)
                append(' ')
                append(merchant.lowercase(Locale.ROOT))
                append(' ')
                items.forEach { append(it.label.lowercase(Locale.ROOT)).append(' ') }
            }
        )

        var bestCategory: CategoryEntity? = null
        var bestScore = 0

        for (cat in categories) {
            val catLower = cat.name.trim().lowercase(Locale.ROOT)
            var score = 0

            // 1. Direct match against user's own category name (supports custom categories cleanly!)
            if (catLower.length >= 3 && expandedFullCorpus.contains(catLower)) {
                score += 14
            }
            val catTokens = catLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
            for (token in catTokens) {
                if (containsKeyword(expandedItemCorpus, token)) {
                    score += 8
                } else if (containsKeyword(expandedFullCorpus, token)) {
                    score += 6
                }
            }

            // 2. Domain theme matching (with specificity weights & custom category alias support)
            if (flowType == FlowType.IN) {
                for ((bucket, words) in inCategoryKeywords) {
                    if (catLower.contains(bucket)) {
                        for (w in words) {
                            if (containsKeyword(expandedFullCorpus, w)) {
                                score += if (w.length >= 5) 6 else 4
                            }
                        }
                    }
                }
            } else {
                for (rule in outCategoryRules) {
                    val excluded = rule.excludedCategoryTokens.any { catLower.contains(it) }
                    val matchesAlias = !excluded && rule.categoryNameAliases.any { alias ->
                        catLower.contains(alias)
                    }
                    if (!matchesAlias) continue

                    // Slight bonus when the category name specifically represents this theme (e.g., "Minuman" vs "Makan & Minum")
                    val isSpecificCategory = rule.categoryNameAliases.firstOrNull()?.let { primary ->
                        catLower.contains(primary)
                    } == true

                    var ruleScore = 0
                    for (kw in rule.keywords) {
                        val hitInItems = containsKeyword(expandedItemCorpus, kw.phrase)
                        val hitInFull = hitInItems || containsKeyword(expandedFullCorpus, kw.phrase)
                        if (hitInItems) {
                            ruleScore += kw.weight
                        } else if (hitInFull) {
                            // Header/merchant matches carry smaller weight than direct item keywords
                            ruleScore += (kw.weight / 2).coerceAtLeast(1)
                        }
                    }
                    if (ruleScore > 0 && isSpecificCategory) {
                        ruleScore += 2
                    }
                    if (rule.themeId == "belanja" && items.size >= 2 && merchant.isNotBlank()) {
                        val merchantLower = merchant.lowercase(Locale.ROOT)
                        val isMinimarketMerchant = listOf(
                            "indomaret", "alfamart", "alfamidi", "superindo",
                            "hypermart", "transmart", "lotte"
                        ).any { merchantLower.contains(it) }
                        if (isMinimarketMerchant) {
                            ruleScore += 18
                        }
                    }
                    score = max(score, ruleScore)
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
