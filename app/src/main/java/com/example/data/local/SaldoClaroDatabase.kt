package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.AccountingCatalog
import com.example.domain.TransactionType

@Database(
    entities = [
        TransactionEntity::class,
        AccountSettingsEntity::class,
        SavedReportEntity::class,
        DepartmentEntity::class,
        CategoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SaldoClaroDatabase : RoomDatabase() {
    abstract fun saldoClaroDao(): SaldoClaroDao

    companion object {
        @Volatile
        private var INSTANCE: SaldoClaroDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN department TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS departments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        notes TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_departments_name ON departments (name)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_type_name ON categories (type, name)")
                seedDefaultCategoriesSql(db)
            }
        }

        private fun seedDefaultCategoriesSql(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            AccountingCatalog.incomeCategories.forEach { name ->
                db.execSQL(
                    "INSERT OR IGNORE INTO categories (name, type, createdAtMillis) VALUES (?, ?, ?)",
                    arrayOf<Any>(name, TransactionType.INCOME.code, now)
                )
            }
            AccountingCatalog.expenseCategories.forEach { name ->
                db.execSQL(
                    "INSERT OR IGNORE INTO categories (name, type, createdAtMillis) VALUES (?, ?, ?)",
                    arrayOf<Any>(name, TransactionType.EXPENSE.code, now)
                )
            }
        }

        fun getInstance(context: Context): SaldoClaroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaldoClaroDatabase::class.java,
                    "saldoclaro_accounting.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultCategoriesSql(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
