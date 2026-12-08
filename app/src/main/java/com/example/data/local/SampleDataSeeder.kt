package com.example.data.local

import com.example.util.DateUtils

object SampleDataSeeder {

    fun defaultCategories(): List<CategoryEntity> = listOf(
        // IN categories
        CategoryEntity(
            name = "Gaji",
            flowType = FlowType.IN,
            icon = "payments",
            color = "#059669",
            monthlyBudget = null,
            sortOrder = 1
        ),
        CategoryEntity(
            name = "Freelance",
            flowType = FlowType.IN,
            icon = "work",
            color = "#0D9488",
            monthlyBudget = null,
            sortOrder = 2
        ),
        CategoryEntity(
            name = "Bonus & Hadiah",
            flowType = FlowType.IN,
            icon = "card_giftcard",
            color = "#10B981",
            monthlyBudget = null,
            sortOrder = 3
        ),
        CategoryEntity(
            name = "Penjualan",
            flowType = FlowType.IN,
            icon = "storefront",
            color = "#16A34A",
            monthlyBudget = null,
            sortOrder = 4
        ),
        CategoryEntity(
            name = "Pemasukan Lain",
            flowType = FlowType.IN,
            icon = "savings",
            color = "#0284C7",
            monthlyBudget = null,
            sortOrder = 5
        ),
        // OUT categories
        CategoryEntity(
            name = "Makan & Minum",
            flowType = FlowType.OUT,
            icon = "restaurant",
            color = "#EA580C",
            monthlyBudget = 1_800_000L,
            sortOrder = 1
        ),
        CategoryEntity(
            name = "Transportasi",
            flowType = FlowType.OUT,
            icon = "directions_car",
            color = "#2563EB",
            monthlyBudget = 750_000L,
            sortOrder = 2
        ),
        CategoryEntity(
            name = "Belanja Harian",
            flowType = FlowType.OUT,
            icon = "shopping_bag",
            color = "#DB2777",
            monthlyBudget = 1_200_000L,
            sortOrder = 3
        ),
        CategoryEntity(
            name = "Tagihan & Utilitas",
            flowType = FlowType.OUT,
            icon = "receipt_long",
            color = "#7C3AED",
            monthlyBudget = 1_100_000L,
            sortOrder = 4
        ),
        CategoryEntity(
            name = "Kopi & Nongkrong",
            flowType = FlowType.OUT,
            icon = "local_cafe",
            color = "#E11D48",
            monthlyBudget = 550_000L,
            sortOrder = 5
        ),
        CategoryEntity(
            name = "Kesehatan",
            flowType = FlowType.OUT,
            icon = "medical_services",
            color = "#0891B2",
            monthlyBudget = 500_000L,
            sortOrder = 6
        ),
        CategoryEntity(
            name = "Pengeluaran Lain",
            flowType = FlowType.OUT,
            icon = "category",
            color = "#64748B",
            monthlyBudget = null,
            sortOrder = 7
        )
    )

    fun defaultBooks(now: Long = System.currentTimeMillis()): List<BookEntity> = listOf(
        BookEntity(
            name = "Kas Harian",
            openingBalance = 2_500_000L,
            currency = "IDR",
            createdAt = now - 30L * 86_400_000L,
            isArchived = false
        ),
        BookEntity(
            name = "Tabungan",
            openingBalance = 8_500_000L,
            currency = "IDR",
            createdAt = now - 25L * 86_400_000L,
            isArchived = false
        ),
        BookEntity(
            name = "Project",
            openingBalance = 1_250_000L,
            currency = "IDR",
            createdAt = now - 20L * 86_400_000L,
            isArchived = false
        )
    )

    fun buildSampleTransactions(
        kasHarianId: Long,
        tabunganId: Long,
        projectId: Long,
        categoryIdByName: Map<String, Long>
    ): List<TransactionEntity> {
        val now = System.currentTimeMillis()
        fun cat(name: String): Long = categoryIdByName[name] ?: categoryIdByName.values.first()

        fun tx(
            bookId: Long,
            catName: String,
            flow: String,
            amount: Long,
            daysOffset: Int,
            hourOffset: Int,
            note: String
        ): TransactionEntity {
            val iso = DateUtils.offsetDaysIso(daysOffset)
            val ts = DateUtils.isoToMillis(iso) + (hourOffset * 3_600_000L)
            return TransactionEntity(
                bookId = bookId,
                categoryId = cat(catName),
                flowType = flow,
                amount = amount,
                txDate = iso,
                occurredAt = ts,
                note = note,
                attachmentPath = null,
                createdAt = now,
                updatedAt = now
            )
        }

        // Ensure dates stay nicely within current month for clear initial dashboard visuals
        val (curYear, curMonth) = DateUtils.currentYearMonth()
        val (monthStartIso, _) = DateUtils.monthRangeIso(curYear, curMonth)
        val todayIso = DateUtils.todayIso()
        val dayOfMonth = todayIso.takeLast(2).toIntOrNull() ?: 15

        fun safeOffset(desiredBackDays: Int): Int {
            val maxBack = (dayOfMonth - 1).coerceAtLeast(0)
            return -desiredBackDays.coerceAtMost(maxBack)
        }

        return listOf(
            // Kas Harian — lively current-month transactions
            tx(kasHarianId, "Gaji", FlowType.IN, 7_500_000L, safeOffset(7), -2, "Gaji bulanan kantor"),
            tx(kasHarianId, "Makan & Minum", FlowType.OUT, 45_000L, 0, -3, "Sarapan & kopi pagi"),
            tx(kasHarianId, "Transportasi", FlowType.OUT, 32_000L, 0, -1, "Ojek online ke kantor"),
            tx(kasHarianId, "Makan & Minum", FlowType.OUT, 68_000L, 0, 1, "Makan siang bareng tim"),
            tx(kasHarianId, "Kopi & Nongkrong", FlowType.OUT, 55_000L, safeOffset(1), 2, "Kopi susu & pastry sore"),
            tx(kasHarianId, "Belanja Harian", FlowType.OUT, 285_000L, safeOffset(1), -1, "Belanja buah, susu & kebutuhan dapur"),
            tx(kasHarianId, "Freelance", FlowType.IN, 1_450_000L, safeOffset(2), 0, "Desain landing page klien"),
            tx(kasHarianId, "Tagihan & Utilitas", FlowType.OUT, 450_000L, safeOffset(2), -2, "Token listrik & WiFi rumah"),
            tx(kasHarianId, "Transportasi", FlowType.OUT, 180_000L, safeOffset(3), -1, "Isi bensin & e-toll"),
            tx(kasHarianId, "Makan & Minum", FlowType.OUT, 135_000L, safeOffset(3), 3, "Makan malam keluarga"),
            tx(kasHarianId, "Belanja Harian", FlowType.OUT, 340_000L, safeOffset(4), 1, "Kebutuhan bulanan supermarket"),
            tx(kasHarianId, "Kesehatan", FlowType.OUT, 165_000L, safeOffset(4), -2, "Vitamin & obat flu"),
            tx(kasHarianId, "Kopi & Nongkrong", FlowType.OUT, 220_000L, safeOffset(5), 4, "Nonton & makan akhir pekan"),
            tx(kasHarianId, "Tagihan & Utilitas", FlowType.OUT, 320_000L, safeOffset(6), -1, "Langganan cloud & air PDAM"),
            tx(kasHarianId, "Makan & Minum", FlowType.OUT, 290_000L, safeOffset(6), 2, "Belanja bahan masak mingguan"),
            tx(kasHarianId, "Bonus & Hadiah", FlowType.IN, 500_000L, safeOffset(5), 0, "Cashback & bonus proyek"),

            // Tabungan
            tx(tabunganId, "Pemasukan Lain", FlowType.IN, 2_000_000L, safeOffset(5), 0, "Sisihkan tabungan rutin bulan ini"),
            tx(tabunganId, "Bonus & Hadiah", FlowType.IN, 750_000L, safeOffset(2), 1, "Bunga deposito & dividen"),
            tx(tabunganId, "Kesehatan", FlowType.OUT, 350_000L, safeOffset(1), 0, "Check-up tahunan"),

            // Project
            tx(projectId, "Freelance", FlowType.IN, 3_200_000L, safeOffset(4), 0, "DP pembuatan aplikasi kasir"),
            tx(projectId, "Penjualan", FlowType.IN, 850_000L, safeOffset(1), 1, "Penjualan template UI"),
            tx(projectId, "Tagihan & Utilitas", FlowType.OUT, 420_000L, safeOffset(3), 0, "Perpanjangan domain & server"),
            tx(projectId, "Kopi & Nongkrong", FlowType.OUT, 140_000L, 0, 0, "Meeting klien di kafe")
        ).map { item ->
            // Guarantee monthStartIso is referenced cleanly if dayOfMonth == 1
            if (item.txDate < monthStartIso) item.copy(txDate = monthStartIso) else item
        }
    }
}
