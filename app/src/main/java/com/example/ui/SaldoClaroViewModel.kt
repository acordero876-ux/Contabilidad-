package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountSettingsEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DepartmentEntity
import com.example.data.local.SaldoClaroDatabase
import com.example.data.local.SavedReportEntity
import com.example.data.local.TransactionEntity
import com.example.data.repository.AccountingRepository
import com.example.domain.AccountingCalculator
import com.example.domain.CurrencyOption
import com.example.domain.FinancialReport
import com.example.domain.HistoricalSummary
import com.example.domain.PeriodRange
import com.example.domain.PeriodType
import com.example.domain.TransactionFilter
import com.example.domain.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    SUMMARY("Resumen"),
    LEDGER("Movimientos"),
    REPORTS("Informes"),
    SETTINGS("Ajustes")
}

private data class FilterInputs(
    val period: PeriodRange,
    val filter: TransactionFilter,
    val searchQuery: String,
    val departmentFilter: String?
)

private data class CatalogInputs(
    val departments: List<DepartmentEntity>,
    val categories: List<CategoryEntity>
)

data class SaldoClaroUiState(
    val settings: AccountSettingsEntity = AccountSettingsEntity(),
    val selectedPeriod: PeriodRange = AccountingCalculator.buildPeriodRange(PeriodType.MONTH, System.currentTimeMillis()),
    val selectedDepartmentFilter: String? = null,
    val report: FinancialReport = AccountingCalculator.generateReport(
        emptyList(),
        AccountSettingsEntity(),
        AccountingCalculator.buildPeriodRange(PeriodType.MONTH, System.currentTimeMillis())
    ),
    val historicalSummary: HistoricalSummary = AccountingCalculator.calculateHistoricalSummary(emptyList(), 0L),
    val savedReports: List<SavedReportEntity> = emptyList(),
    val departments: List<DepartmentEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val filter: TransactionFilter = TransactionFilter.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

class SaldoClaroViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AccountingRepository(
        SaldoClaroDatabase.getInstance(application).saldoClaroDao()
    )

    private val _selectedPeriod = MutableStateFlow(
        AccountingCalculator.buildPeriodRange(PeriodType.MONTH, System.currentTimeMillis())
    )
    private val _filter = MutableStateFlow(TransactionFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _departmentFilter = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
        }
    }

    private val filterInputs = combine(
        _selectedPeriod,
        _filter,
        _searchQuery,
        _departmentFilter
    ) { period, filter, query, dept ->
        FilterInputs(period, filter, query, dept)
    }

    private val catalogInputs = combine(
        repository.departments,
        repository.categories
    ) { departments, categories ->
        CatalogInputs(departments, categories)
    }

    val uiState: StateFlow<SaldoClaroUiState> = combine(
        repository.settings,
        repository.allTransactionsAsc,
        repository.savedReports,
        filterInputs,
        catalogInputs
    ) { settings, transactions, saved, filters, catalogs ->
        val validDeptFilter = filters.departmentFilter?.takeIf { filterName ->
            catalogs.departments.any { it.name == filterName } || transactions.any { it.department == filterName }
        }
        val report = AccountingCalculator.generateReport(
            allTransactionsAsc = transactions,
            settings = settings,
            period = filters.period,
            departmentFilter = validDeptFilter,
            knownDepartments = catalogs.departments.map { it.name }
        )
        val historical = AccountingCalculator.calculateHistoricalSummary(transactions, settings.initialBalanceCents)
        SaldoClaroUiState(
            settings = settings,
            selectedPeriod = filters.period,
            selectedDepartmentFilter = validDeptFilter,
            report = report,
            historicalSummary = historical,
            savedReports = saved,
            departments = catalogs.departments,
            categories = catalogs.categories,
            filter = filters.filter,
            searchQuery = filters.searchQuery,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SaldoClaroUiState()
    )

    fun setPeriodType(type: PeriodType) {
        if (type == _selectedPeriod.value.type && type != PeriodType.CUSTOM) return
        val anchor = if (type == PeriodType.CUSTOM) {
            System.currentTimeMillis()
        } else {
            _selectedPeriod.value.startMillis
        }
        _selectedPeriod.value = AccountingCalculator.buildPeriodRange(type, anchor)
    }

    fun setCustomRange(startLocalDayMillis: Long, endLocalDayMillis: Long) {
        _selectedPeriod.value = AccountingCalculator.buildCustomRange(startLocalDayMillis, endLocalDayMillis)
    }

    fun shiftPeriod(delta: Int) {
        _selectedPeriod.value = AccountingCalculator.shiftPeriod(_selectedPeriod.value, delta)
    }

    fun jumpToCurrentPeriod() {
        val currentType = _selectedPeriod.value.type
        val targetType = if (currentType == PeriodType.CUSTOM) PeriodType.MONTH else currentType
        _selectedPeriod.value = AccountingCalculator.buildPeriodRange(targetType, System.currentTimeMillis())
    }

    fun setFilter(filter: TransactionFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setDepartmentFilter(departmentName: String?) {
        _departmentFilter.value = departmentName
    }

    fun saveTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            val isNew = transaction.id == 0L
            repository.saveTransaction(transaction)
            _snackbarMessage.value = if (isNew) {
                if (transaction.type == "INCOME") "Ingreso registrado y balance actualizado"
                else "Egreso registrado y balance actualizado"
            } else {
                "Movimiento actualizado"
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransactionById(id)
            _snackbarMessage.value = "Movimiento eliminado"
        }
    }

    fun updateLedgerAndInitialBalance(ledgerName: String, initialBalanceCents: Long) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(
                current.copy(
                    ledgerName = ledgerName,
                    initialBalanceCents = initialBalanceCents
                )
            )
            _snackbarMessage.value = "Saldo inicial y libro actualizados"
        }
    }

    fun updateCurrency(option: CurrencyOption) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(
                current.copy(
                    currencyCode = option.code,
                    currencySymbol = option.symbol
                )
            )
            _snackbarMessage.value = "Moneda actualizada a ${option.code}"
        }
    }

    // Departments CRUD
    fun addDepartment(name: String, notes: String) {
        viewModelScope.launch {
            repository.addDepartment(name, notes)
                .onSuccess { _snackbarMessage.value = "Departamento «${name.trim()}» agregado" }
                .onFailure { _snackbarMessage.value = "No se pudo agregar el departamento (puede estar duplicado)" }
        }
    }

    fun updateDepartment(existing: DepartmentEntity, newName: String, newNotes: String) {
        viewModelScope.launch {
            repository.updateDepartment(existing, newName, newNotes)
                .onSuccess {
                    if (_departmentFilter.value == existing.name) {
                        _departmentFilter.value = newName.trim()
                    }
                    _snackbarMessage.value = "Departamento actualizado"
                }
                .onFailure { _snackbarMessage.value = "No se pudo actualizar el departamento" }
        }
    }

    fun deleteDepartment(department: DepartmentEntity) {
        viewModelScope.launch {
            repository.deleteDepartment(department)
            if (_departmentFilter.value == department.name) {
                _departmentFilter.value = null
            }
            _snackbarMessage.value = "Departamento eliminado"
        }
    }

    // Categories CRUD
    fun addCategory(name: String, type: TransactionType) {
        viewModelScope.launch {
            repository.addCategory(name, type)
                .onSuccess { _snackbarMessage.value = "Categoría «${name.trim()}» agregada" }
                .onFailure { _snackbarMessage.value = "No se pudo agregar la categoría (puede estar duplicada)" }
        }
    }

    fun renameCategory(existing: CategoryEntity, newName: String) {
        viewModelScope.launch {
            repository.renameCategory(existing, newName)
                .onSuccess { _snackbarMessage.value = "Categoría actualizada" }
                .onFailure { _snackbarMessage.value = "No se pudo renombrar la categoría" }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            _snackbarMessage.value = "Categoría eliminada"
        }
    }

    fun saveReportSnapshot(title: String, notes: String) {
        val report = uiState.value.report
        val periodLabelWithDept = if (!report.departmentFilter.isNullOrBlank()) {
            "${report.period.label} · ${report.departmentFilter}"
        } else {
            report.period.label
        }
        viewModelScope.launch {
            val snapshot = SavedReportEntity(
                title = title,
                periodType = report.period.type.name,
                periodLabel = periodLabelWithDept,
                startDateMillis = report.period.startMillis,
                endDateMillis = report.period.endExclusiveMillis,
                previousBalanceCents = report.previousBalanceCents,
                totalIncomeCents = report.totalIncomeCents,
                totalExpenseCents = report.totalExpenseCents,
                netChangeCents = report.netChangeCents,
                currentBalanceCents = report.currentBalanceCents,
                transactionCount = report.entries.size,
                notes = notes
            )
            repository.saveReport(snapshot)
            _snackbarMessage.value = "Cierre contable guardado"
        }
    }

    fun deleteSavedReport(report: SavedReportEntity) {
        viewModelScope.launch {
            repository.deleteReport(report)
            _snackbarMessage.value = "Informe eliminado"
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _departmentFilter.value = null
            _selectedPeriod.value = AccountingCalculator.buildPeriodRange(PeriodType.MONTH, System.currentTimeMillis())
            _snackbarMessage.value = "Todos los registros fueron eliminados"
        }
    }

    fun postMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }
}
