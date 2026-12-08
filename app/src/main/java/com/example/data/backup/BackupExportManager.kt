package com.example.data.backup

import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.TransactionEntity
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val books: List<BookEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>
)

sealed class BackupParseResult {
    data class Valid(val payload: BackupPayload) : BackupParseResult()
    data class Invalid(val errorMessage: String) : BackupParseResult()
}

object BackupExportManager {
    private const val CURRENT_SCHEMA_VERSION = 1

    fun exportToCsv(
        books: List<BookEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val booksById = books.associateBy { it.id }
        val categoriesById = categories.associateBy { it.id }

        val sb = StringBuilder()
        // UTF-8 BOM for clean Excel compatibility
        sb.append('\uFEFF')
        sb.appendLine("Tanggal,Waktu,Buku Kas,Tipe,Kategori,Nominal,Mata Uang,Catatan,Lampiran")

        val sorted = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.txDate }
                .thenByDescending { it.occurredAt }
        )

        for (tx in sorted) {
            val book = booksById[tx.bookId]
            val category = categoriesById[tx.categoryId]
            val typeLabel = if (tx.flowType == FlowType.IN) "Uang Masuk (IN)" else "Uang Keluar (OUT)"
            val fields = listOf(
                tx.txDate,
                DateUtils.formatTime(tx.occurredAt),
                book?.name ?: "Buku #${tx.bookId}",
                typeLabel,
                category?.name ?: "Kategori #${tx.categoryId}",
                tx.amount.toString(),
                book?.currency ?: "IDR",
                tx.note,
                if (tx.attachmentPath.isNullOrBlank()) "" else "Ada lampiran lokal"
            )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun exportToJson(
        books: List<BookEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "KasFlo")
            put("schema_version", CURRENT_SCHEMA_VERSION)
            put("exported_at", System.currentTimeMillis())

            put("books", JSONArray().apply {
                for (b in books) {
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        put("opening_balance", b.openingBalance)
                        put("currency", b.currency)
                        put("created_at", b.createdAt)
                        put("is_archived", b.isArchived)
                    })
                }
            })

            put("categories", JSONArray().apply {
                for (c in categories) {
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("flow_type", c.flowType)
                        put("icon", c.icon)
                        put("color", c.color)
                        if (c.monthlyBudget != null) {
                            put("monthly_budget", c.monthlyBudget)
                        } else {
                            put("monthly_budget", JSONObject.NULL)
                        }
                        put("sort_order", c.sortOrder)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                for (t in transactions) {
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("book_id", t.bookId)
                        put("category_id", t.categoryId)
                        put("flow_type", t.flowType)
                        put("amount", t.amount)
                        put("tx_date", t.txDate)
                        put("occurred_at", t.occurredAt)
                        put("note", t.note)
                        if (!t.attachmentPath.isNullOrBlank()) {
                            put("attachment_path", t.attachmentPath)
                        } else {
                            put("attachment_path", JSONObject.NULL)
                        }
                        put("created_at", t.createdAt)
                        put("updated_at", t.updatedAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseAndValidateBackup(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Invalid("File backup kosong.")
        }
        return try {
            val root = JSONObject(rawJson)
            val version = root.optInt("schema_version", -1)
            if (version != CURRENT_SCHEMA_VERSION) {
                return BackupParseResult.Invalid(
                    "Versi format backup tidak didukung (ditemukan: $version, diharapkan: $CURRENT_SCHEMA_VERSION)."
                )
            }

            val booksArr = root.optJSONArray("books")
                ?: return BackupParseResult.Invalid("Struktur backup tidak memiliki daftar 'books'.")
            val catsArr = root.optJSONArray("categories")
                ?: return BackupParseResult.Invalid("Struktur backup tidak memiliki daftar 'categories'.")
            val txArr = root.optJSONArray("transactions")
                ?: return BackupParseResult.Invalid("Struktur backup tidak memiliki daftar 'transactions'.")

            if (booksArr.length() == 0) {
                return BackupParseResult.Invalid("Backup harus memiliki minimal 1 buku kas.")
            }
            if (catsArr.length() == 0) {
                return BackupParseResult.Invalid("Backup harus memiliki minimal 1 kategori.")
            }

            val books = mutableListOf<BookEntity>()
            val bookIds = mutableSetOf<Long>()
            for (i in 0 until booksArr.length()) {
                val obj = booksArr.getJSONObject(i)
                val id = obj.optLong("id", -1L)
                val name = obj.optString("name", "").trim()
                if (id <= 0L || name.isEmpty()) {
                    return BackupParseResult.Invalid("Data buku kas pada indeks $i tidak valid (id/nama kosong).")
                }
                if (!bookIds.add(id)) {
                    return BackupParseResult.Invalid("Ditemukan duplikat ID buku kas: $id.")
                }
                val currency = obj.optString("currency", "IDR").ifBlank { "IDR" }
                books.add(
                    BookEntity(
                        id = id,
                        name = name,
                        openingBalance = obj.optLong("opening_balance", 0L),
                        currency = currency,
                        createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("is_archived", false)
                    )
                )
            }

            if (books.all { it.isArchived }) {
                return BackupParseResult.Invalid("Minimal harus ada 1 buku kas yang aktif (tidak diarsipkan).")
            }

            val categories = mutableListOf<CategoryEntity>()
            val categoryIds = mutableSetOf<Long>()
            for (i in 0 until catsArr.length()) {
                val obj = catsArr.getJSONObject(i)
                val id = obj.optLong("id", -1L)
                val name = obj.optString("name", "").trim()
                val flowType = obj.optString("flow_type", "")
                if (id <= 0L || name.isEmpty() || !FlowType.isValid(flowType)) {
                    return BackupParseResult.Invalid("Data kategori pada indeks $i tidak valid.")
                }
                if (!categoryIds.add(id)) {
                    return BackupParseResult.Invalid("Ditemukan duplikat ID kategori: $id.")
                }
                val budgetVal = if (obj.isNull("monthly_budget")) null else obj.optLong("monthly_budget", 0L).takeIf { it > 0L }
                categories.add(
                    CategoryEntity(
                        id = id,
                        name = name,
                        flowType = flowType,
                        icon = obj.optString("icon", "category").ifBlank { "category" },
                        color = obj.optString("color", "#0D9488").ifBlank { "#0D9488" },
                        monthlyBudget = budgetVal,
                        sortOrder = obj.optInt("sort_order", i)
                    )
                )
            }

            val transactions = mutableListOf<TransactionEntity>()
            val txIds = mutableSetOf<Long>()
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val id = obj.optLong("id", -1L)
                val bookId = obj.optLong("book_id", -1L)
                val categoryId = obj.optLong("category_id", -1L)
                val flowType = obj.optString("flow_type", "")
                val amount = obj.optLong("amount", -1L)
                val txDate = obj.optString("tx_date", "")

                if (id <= 0L || !txIds.add(id)) {
                    return BackupParseResult.Invalid("ID transaksi pada indeks $i tidak valid atau duplikat.")
                }
                if (bookId !in bookIds) {
                    return BackupParseResult.Invalid("Transaksi #$id merujuk buku kas ($bookId) yang tidak ada.")
                }
                if (categoryId !in categoryIds) {
                    return BackupParseResult.Invalid("Transaksi #$id merujuk kategori ($categoryId) yang tidak ada.")
                }
                if (!FlowType.isValid(flowType)) {
                    return BackupParseResult.Invalid("Tipe arus kas transaksi #$id tidak valid ($flowType).")
                }
                if (amount <= 0L) {
                    return BackupParseResult.Invalid("Nominal transaksi #$id harus bilangan bulat positif.")
                }
                if (!DateUtils.isValidIsoDate(txDate)) {
                    return BackupParseResult.Invalid("Format tanggal transaksi #$id tidak valid ($txDate).")
                }

                val attachment = if (obj.isNull("attachment_path")) null else obj.optString("attachment_path").ifBlank { null }
                val occurredAt = obj.optLong("occurred_at", DateUtils.isoToMillis(txDate))
                val createdAt = obj.optLong("created_at", occurredAt)
                val updatedAt = obj.optLong("updated_at", createdAt)

                transactions.add(
                    TransactionEntity(
                        id = id,
                        bookId = bookId,
                        categoryId = categoryId,
                        flowType = flowType,
                        amount = amount,
                        txDate = txDate,
                        occurredAt = occurredAt,
                        note = obj.optString("note", ""),
                        attachmentPath = attachment,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )
            }

            BackupParseResult.Valid(
                BackupPayload(
                    schemaVersion = version,
                    exportedAt = root.optLong("exported_at", System.currentTimeMillis()),
                    books = books,
                    categories = categories,
                    transactions = transactions
                )
            )
        } catch (e: Exception) {
            BackupParseResult.Invalid("File JSON tidak dapat dibaca atau rusak: ${e.localizedMessage ?: "format tidak valid"}")
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
