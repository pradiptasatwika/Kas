package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object FlowType {
    const val IN = "IN"
    const val OUT = "OUT"

    fun isValid(value: String): Boolean = value == IN || value == OUT
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "opening_balance")
    val openingBalance: Long = 0L,
    val currency: String = "IDR",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "flow_type")
    val flowType: String,
    val icon: String,
    val color: String,
    @ColumnInfo(name = "monthly_budget")
    val monthlyBudget: Long? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["book_id"]),
        Index(value = ["category_id"]),
        Index(value = ["tx_date"]),
        Index(value = ["book_id", "tx_date"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "book_id")
    val bookId: Long,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "flow_type")
    val flowType: String,
    val amount: Long,
    @ColumnInfo(name = "tx_date")
    val txDate: String,
    @ColumnInfo(name = "occurred_at")
    val occurredAt: Long = System.currentTimeMillis(),
    val note: String = "",
    @ColumnInfo(name = "attachment_path")
    val attachmentPath: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
