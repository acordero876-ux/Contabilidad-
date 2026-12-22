package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.TransactionType
import com.example.ui.components.CategoriesManagerSheet
import com.example.ui.components.DepartmentsManagerSheet
import com.example.ui.components.InitialBalanceDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SummaryScreen

@Composable
fun SaldoClaroApp(
    viewModel: SaldoClaroViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.SUMMARY) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editorDefaultType by remember { mutableStateOf(TransactionType.INCOME) }
    var showInitialBalanceDialog by remember { mutableStateOf(false) }
    var showDepartmentsSheet by remember { mutableStateOf(false) }
    var showCategoriesSheet by remember { mutableStateOf(false) }
    var categoriesInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    // Back handler returns to Resumen from secondary tabs
    BackHandler(enabled = currentTab != AppTab.SUMMARY) {
        currentTab = AppTab.SUMMARY
    }

    val openNewTransaction: (TransactionType) -> Unit = { type ->
        editingTransaction = null
        editorDefaultType = type
        showEditorSheet = true
    }
    val openEditTransaction: (TransactionEntity) -> Unit = { tx ->
        editingTransaction = tx
        editorDefaultType = TransactionType.fromCode(tx.type)
        showEditorSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppTab.SUMMARY || currentTab == AppTab.LEDGER) {
                    FloatingActionButton(
                        onClick = { openNewTransaction(TransactionType.INCOME) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_movement)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.SUMMARY -> SummaryScreen(
                                state = state,
                                onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                onNextPeriod = { viewModel.shiftPeriod(1) },
                                onJumpCurrentPeriod = viewModel::jumpToCurrentPeriod,
                                onAddTransaction = openNewTransaction,
                                onEditTransaction = openEditTransaction,
                                onOpenInitialBalance = { showInitialBalanceDialog = true },
                                onOpenDepartments = { showDepartmentsSheet = true },
                                onOpenCategories = {
                                    categoriesInitialType = TransactionType.EXPENSE
                                    showCategoriesSheet = true
                                },
                                onNavigateToLedger = { currentTab = AppTab.LEDGER },
                                onNavigateToReports = { currentTab = AppTab.REPORTS }
                            )
                            AppTab.LEDGER -> LedgerScreen(
                                state = state,
                                onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                onNextPeriod = { viewModel.shiftPeriod(1) },
                                onJumpCurrentPeriod = viewModel::jumpToCurrentPeriod,
                                onFilterChange = viewModel::setFilter,
                                onSearchChange = viewModel::setSearchQuery,
                                onAddTransaction = openNewTransaction,
                                onEditTransaction = openEditTransaction
                            )
                            AppTab.REPORTS -> ReportsScreen(
                                state = state,
                                onSelectPeriodType = viewModel::setPeriodType,
                                onSetCustomRange = viewModel::setCustomRange,
                                onSelectDepartmentFilter = viewModel::setDepartmentFilter,
                                onOpenDepartments = { showDepartmentsSheet = true },
                                onOpenCategories = {
                                    categoriesInitialType = TransactionType.EXPENSE
                                    showCategoriesSheet = true
                                },
                                onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                onNextPeriod = { viewModel.shiftPeriod(1) },
                                onJumpCurrentPeriod = viewModel::jumpToCurrentPeriod,
                                onSaveReportSnapshot = viewModel::saveReportSnapshot,
                                onDeleteSavedReport = viewModel::deleteSavedReport,
                                onShowMessage = viewModel::postMessage
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onOpenInitialBalance = { showInitialBalanceDialog = true },
                                onOpenDepartments = { showDepartmentsSheet = true },
                                onOpenCategories = {
                                    categoriesInitialType = TransactionType.EXPENSE
                                    showCategoriesSheet = true
                                },
                                onSelectCurrency = viewModel::updateCurrency,
                                onResetAllData = viewModel::resetAllData
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        val defaultDate = remember(state.selectedPeriod) {
            val today = System.currentTimeMillis()
            if (today >= state.selectedPeriod.startMillis && today < state.selectedPeriod.endExclusiveMillis) {
                today
            } else {
                state.selectedPeriod.startMillis
            }
        }
        TransactionEditorSheet(
            initialTransaction = editingTransaction,
            defaultType = editorDefaultType,
            defaultDateMillis = defaultDate,
            currencySymbol = state.settings.currencySymbol,
            categories = state.categories,
            departments = state.departments,
            onOpenDepartmentsManager = { showDepartmentsSheet = true },
            onOpenCategoriesManager = { type ->
                categoriesInitialType = type
                showCategoriesSheet = true
            },
            onDismiss = {
                showEditorSheet = false
                editingTransaction = null
            },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showEditorSheet = false
                editingTransaction = null
            },
            onDelete = { id ->
                viewModel.deleteTransaction(id)
                showEditorSheet = false
                editingTransaction = null
            }
        )
    }

    if (showInitialBalanceDialog) {
        InitialBalanceDialog(
            settings = state.settings,
            onDismiss = { showInitialBalanceDialog = false },
            onSave = { name, balanceCents ->
                viewModel.updateLedgerAndInitialBalance(name, balanceCents)
                showInitialBalanceDialog = false
            }
        )
    }

    if (showDepartmentsSheet) {
        DepartmentsManagerSheet(
            departments = state.departments,
            onAddDepartment = viewModel::addDepartment,
            onUpdateDepartment = viewModel::updateDepartment,
            onDeleteDepartment = viewModel::deleteDepartment,
            onDismiss = { showDepartmentsSheet = false }
        )
    }

    if (showCategoriesSheet) {
        CategoriesManagerSheet(
            categories = state.categories,
            initialType = categoriesInitialType,
            onAddCategory = viewModel::addCategory,
            onRenameCategory = viewModel::renameCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onDismiss = { showCategoriesSheet = false }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.SUMMARY -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppTab.LEDGER -> if (selected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
    AppTab.REPORTS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
