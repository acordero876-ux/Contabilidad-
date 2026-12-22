package com.example.data.repository

import com.example.data.local.AccountSettingsEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DepartmentEntity
import com.example.data.local.SaldoClaroDao
import com.example.data.local.SavedReportEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AccountingCatalog
import com.example.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AccountingRepository(private val dao: SaldoClaroDao) {

    val allTransactionsAsc: Flow<List<TransactionEntity>> = dao.observeAllTransactionsAsc()

    val settings: Flow<AccountSettingsEntity> = dao.observeSettings()
        .map { it ?: AccountSettingsEntity() }

    val savedReports: Flow<List<SavedReportEntity>> = dao.observeSavedReports()

    val departments: Flow<List<DepartmentEntity>> = dao.observeDepartments()

    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()

    suspend fun ensureDefaultCategoriesSeeded() {
        if (dao.countCategories() == 0) {
            seedDefaultCategories()
        }
    }

    private suspend fun seedDefaultCategories() {
        val now = System.currentTimeMillis()
        val defaults = buildList {
            AccountingCatalog.incomeCategories.forEach {
                add(CategoryEntity(name = it, type = TransactionType.INCOME.code, createdAtMillis = now))
            }
            AccountingCatalog.expenseCategories.forEach {
                add(CategoryEntity(name = it, type = TransactionType.EXPENSE.code, createdAtMillis = now))
            }
        }
        dao.insertCategoriesIgnore(defaults)
    }

    suspend fun saveTransaction(transaction: TransactionEntity): Long {
        return if (transaction.id == 0L) {
            dao.insertTransaction(transaction)
        } else {
            dao.updateTransaction(transaction)
            transaction.id
        }
    }

    suspend fun deleteTransactionById(id: Long) {
        dao.deleteTransactionById(id)
    }

    suspend fun updateSettings(settings: AccountSettingsEntity) {
        dao.upsertSettings(settings.copy(id = 1, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun saveReport(report: SavedReportEntity): Long {
        return dao.insertReport(report)
    }

    suspend fun deleteReport(report: SavedReportEntity) {
        dao.deleteReport(report)
    }

    // Departments
    suspend fun addDepartment(name: String, notes: String): Result<Long> = runCatching {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Ingresa un nombre para el departamento" }
        dao.insertDepartment(DepartmentEntity(name = clean, notes = notes.trim()))
    }

    suspend fun updateDepartment(existing: DepartmentEntity, newName: String, newNotes: String): Result<Unit> =
        runCatching {
            val clean = newName.trim()
            require(clean.isNotEmpty()) { "Ingresa un nombre para el departamento" }
            dao.renameDepartmentAndSync(
                department = existing.copy(notes = newNotes.trim()),
                oldName = existing.name,
                newName = clean
            )
        }

    suspend fun deleteDepartment(department: DepartmentEntity) {
        dao.deleteDepartment(department)
    }

    // Categories
    suspend fun addCategory(name: String, type: TransactionType): Result<Long> = runCatching {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Ingresa un nombre para la categoría" }
        dao.insertCategory(CategoryEntity(name = clean, type = type.code))
    }

    suspend fun renameCategory(existing: CategoryEntity, newName: String): Result<Unit> = runCatching {
        val clean = newName.trim()
        require(clean.isNotEmpty()) { "Ingresa un nombre para la categoría" }
        dao.renameCategoryAndSync(
            category = existing,
            oldName = existing.name,
            newName = clean
        )
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        dao.deleteCategory(category)
    }

    suspend fun resetAllData() {
        dao.deleteAllTransactions()
        dao.deleteAllReports()
        dao.deleteAllDepartments()
        dao.deleteAllCategories()
        seedDefaultCategories()
        dao.upsertSettings(AccountSettingsEntity())
    }
}
