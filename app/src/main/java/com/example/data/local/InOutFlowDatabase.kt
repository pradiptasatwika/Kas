package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookEntity::class,
        CategoryEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class InOutFlowDatabase : RoomDatabase() {
    abstract fun dao(): InOutFlowDao

    companion object {
        @Volatile
        private var INSTANCE: InOutFlowDatabase? = null

        fun getInstance(context: Context): InOutFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InOutFlowDatabase::class.java,
                    "inout_flow.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
