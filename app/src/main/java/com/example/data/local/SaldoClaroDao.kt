package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SaldoClaroDao {

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateMillis ASC, createdAtMillis ASC, id ASC")
    fun observeAllTransactionsAsc(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("UPDATE transactions SET category = :newName WHERE category = :oldName AND type = :type")
    suspend fun renameCategoryInTransactions(oldName: String, newName: String, type: String)

    @Query("UPDATE transactions SET department = :newName WHERE department = :oldName")
    suspend fun renameDepartmentInTransactions(oldName: String, newName: String)

    // Account settings
    @Query("SELECT * FROM account_settings WHERE id = 1")
    fun observeSettings(): Flow<AccountSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AccountSettingsEntity)

    // Saved reports
    @Query("SELECT * FROM saved_reports ORDER BY createdAtMillis DESC")
    fun observeSavedReports(): Flow<List<SavedReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: SavedReportEntity): Long

    @Delete
    suspend fun deleteReport(report: SavedReportEntity)

    @Query("DELETE FROM saved_reports")
    suspend fun deleteAllReports()

    // Departments
    @Query("SELECT * FROM departments ORDER BY name COLLATE NOCASE ASC")
    fun observeDepartments(): Flow<List<DepartmentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDepartment(department: DepartmentEntity): Long

    @Update
    suspend fun updateDepartment(department: DepartmentEntity)

    @Delete
    suspend fun deleteDepartment(department: DepartmentEntity)

    @Query("DELETE FROM departments")
    suspend fun deleteAllDepartments()

    @Transaction
    suspend fun renameDepartmentAndSync(department: DepartmentEntity, oldName: String, newName: String) {
        updateDepartment(department.copy(name = newName))
        if (oldName != newName) {
            renameDepartmentInTransactions(oldName, newName)
        }
    }

    // Categories
    @Query("SELECT * FROM categories ORDER BY type ASC, name COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIgnore(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Transaction
    suspend fun renameCategoryAndSync(category: CategoryEntity, oldName: String, newName: String) {
        updateCategory(category.copy(name = newName))
        if (oldName != newName) {
            renameCategoryInTransactions(oldName, newName, category.type)
        }
    }
}
