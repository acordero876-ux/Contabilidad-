package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedReportEntity
import com.example.domain.Formatters
import com.example.domain.PeriodType
import com.example.domain.ReportExporter
import com.example.ui.SaldoClaroUiState
import com.example.ui.components.BalanceBridgeChart
import com.example.ui.components.CategoryDonutBreakdown
import com.example.ui.components.CustomRangePickerDialog
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.PeriodNavigatorBar
import com.example.ui.components.SaveReportSnapshotDialog
import com.example.ui.components.SavedReportDetailDialog
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatementLineItem
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme

@Composable
fun ReportsScreen(
    state: SaldoClaroUiState,
    onSelectPeriodType: (PeriodType) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    onSelectDepartmentFilter: (String?) -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenCategories: () -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpCurrentPeriod: () -> Unit,
    onSaveReportSnapshot: (String, String) -> Unit,
    onDeleteSavedReport: (SavedReportEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report = state.report
    val sym = report.currencySymbol
    val ledger = SaldoClaroTheme.ledgerColors

    var showIncomeCategories by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }
    var selectedSavedReport by remember { mutableStateOf<SavedReportEntity?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Column {
                    Text(
                        text = "Informes",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Estado de ingresos, egresos y conciliación de balances",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Period type selector chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodType.entries.forEach { pType ->
                        val selected = state.selectedPeriod.type == pType
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (pType == PeriodType.CUSTOM) {
                                    showRangePicker = true
                                } else {
                                    onSelectPeriodType(pType)
                                }
                            },
                            label = { Text(pType.label) },
                            leadingIcon = if (pType == PeriodType.CUSTOM) {
                                { Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("period_chip_${pType.name.lowercase()}")
                        )
                    }
                }
            }

            // Period navigator
            item {
                PeriodNavigatorBar(
                    periodLabel = report.period.label,
                    onPrev = onPrevPeriod,
                    onNext = onNextPeriod,
                    onLabelClick = if (state.selectedPeriod.type == PeriodType.CUSTOM) {
                        { showRangePicker = true }
                    } else onJumpCurrentPeriod
                )
            }

            // Department filter bar (always shows button to add/manage departments + filter chips)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.selectedDepartmentFilter == null,
                        onClick = { onSelectDepartmentFilter(null) },
                        label = { Text("Todos los deptos.") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Apartment, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    state.departments.forEach { dept ->
                        FilterChip(
                            selected = state.selectedDepartmentFilter == dept.name,
                            onClick = { onSelectDepartmentFilter(dept.name) },
                            label = { Text(dept.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenDepartments,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("reports_add_department_button")
                    ) {
                        Text("+ Depto.")
                    }
                }
            }

            // Formal Accounting Statement Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("formal_statement_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ESTADO DE RESULTADOS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (report.departmentFilter.isNullOrBlank()) report.ledgerName
                                    else "${report.ledgerName} · ${report.departmentFilter}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${report.entries.size} mov.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = ledger.cardBorder)
                        Spacer(Modifier.height(6.dp))

                        StatementLineItem(
                            label = "Balance anterior",
                            caption = "Saldo inicial + ${report.previousEntryCount} mov. previos",
                            amountText = Formatters.formatMoney(report.previousBalanceCents, sym),
                            amountColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatementLineItem(
                            label = "Total ingresos (+)",
                            caption = "${report.entries.count { it.entity.type == "INCOME" }} entradas en el período",
                            amountText = Formatters.formatMoney(report.totalIncomeCents, sym, showPlus = true),
                            amountColor = ledger.income
                        )
                        StatementLineItem(
                            label = "Total egresos (−)",
                            caption = "${report.entries.count { it.entity.type == "EXPENSE" }} salidas en el período",
                            amountText = Formatters.formatMoney(-report.totalExpenseCents, sym),
                            amountColor = ledger.expense
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ledger.cardBorder)

                        StatementLineItem(
                            label = "Resultado neto del período (=)",
                            amountText = Formatters.formatMoney(report.netChangeCents, sym, showPlus = true),
                            amountColor = if (report.netChangeCents >= 0) ledger.income else ledger.expense,
                            isBold = true
                        )

                        // Double accounting ledger rule
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        Spacer(Modifier.height(4.dp))

                        StatementLineItem(
                            label = "Balance actual al cierre",
                            caption = "Anterior + Ingresos − Egresos",
                            amountText = Formatters.formatMoney(report.currentBalanceCents, sym),
                            amountColor = if (report.currentBalanceCents >= 0) MaterialTheme.colorScheme.primary else ledger.expense,
                            isBold = true
                        )

                        if (report.byDepartment.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = ledger.cardBorder)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "TOTALES POR DEPARTAMENTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            report.byDepartment.forEach { dept ->
                                StatementLineItem(
                                    label = dept.department,
                                    caption = "Ant ${Formatters.formatMoney(dept.previousBalanceCents, sym)} · +${Formatters.formatMoney(dept.incomeCents, sym)} · −${Formatters.formatMoney(dept.expenseCents, sym)}",
                                    amountText = Formatters.formatMoney(dept.currentBalanceCents, sym),
                                    amountColor = if (dept.currentBalanceCents >= 0) MaterialTheme.colorScheme.primary else ledger.expense
                                )
                            }
                            if (report.byDepartment.size > 1) {
                                val deptTotalBalance = report.byDepartment.sumOf { it.currentBalanceCents }
                                HorizontalDivider(color = ledger.cardBorder.copy(alpha = 0.7f))
                                StatementLineItem(
                                    label = "Total departamentos",
                                    amountText = Formatters.formatMoney(deptTotalBalance, sym),
                                    amountColor = if (deptTotalBalance >= 0) MaterialTheme.colorScheme.primary else ledger.expense,
                                    isBold = true
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Export & Save actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.exportAndSharePdf(context, report)
                                        .onFailure { onShowMessage("No se pudo exportar el PDF") }
                                },
                                modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.exportAndShareCsv(context, report)
                                        .onFailure { onShowMessage("No se pudo exportar el CSV") }
                                },
                                modifier = Modifier.weight(1f).testTag("export_csv_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.shareText(
                                        context,
                                        "Informe ${report.period.label} — ${report.ledgerName}",
                                        ReportExporter.buildTextSummary(report)
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("share_text_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Texto", maxLines = 1)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("save_report_snapshot_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar cierre contable")
                        }
                    }
                }
            }

            // Per-department breakdown inside the report
            if (report.byDepartment.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_departments_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ledger.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Por departamento",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Balances, ingresos y egresos por área",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${report.byDepartment.size} ${if (report.byDepartment.size == 1) "depto." else "deptos."}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = ledger.cardBorder)

                            report.byDepartment.forEachIndexed { idx, dept ->
                                val isFiltered = state.selectedDepartmentFilter == dept.department
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (dept.department != "General") {
                                                onSelectDepartmentFilter(if (isFiltered) null else dept.department)
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Apartment,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = dept.department,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "(${dept.transactionCount} mov.)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.formatMoney(dept.currentBalanceCents, sym),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = LedgerMono,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (dept.currentBalanceCents >= 0) MaterialTheme.colorScheme.primary else ledger.expense
                                            )
                                            Text(
                                                text = "Total actual",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Ant: ${Formatters.formatMoney(dept.previousBalanceCents, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${Formatters.formatMoney(dept.incomeCents, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = ledger.income,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "−${Formatters.formatMoney(dept.expenseCents, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = ledger.expense,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (idx < report.byDepartment.lastIndex) {
                                    HorizontalDivider(color = ledger.cardBorder.copy(alpha = 0.7f))
                                }
                            }

                            if (report.byDepartment.size > 1) {
                                val sumPrev = report.byDepartment.sumOf { it.previousBalanceCents }
                                val sumIncome = report.byDepartment.sumOf { it.incomeCents }
                                val sumExpense = report.byDepartment.sumOf { it.expenseCents }
                                val sumCurrent = report.byDepartment.sumOf { it.currentBalanceCents }
                                val sumCount = report.byDepartment.sumOf { it.transactionCount }
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 4.dp),
                                    thickness = 1.2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp, start = 4.dp, end = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Total departamentos ($sumCount mov.)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = Formatters.formatMoney(sumCurrent, sym),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = LedgerMono,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (sumCurrent >= 0) MaterialTheme.colorScheme.primary else ledger.expense
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Ant: ${Formatters.formatMoney(sumPrev, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${Formatters.formatMoney(sumIncome, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = ledger.income,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "−${Formatters.formatMoney(sumExpense, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                            color = ledger.expense,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Waterfall Balance Bridge Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Conciliación visual de balance",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Del balance anterior al balance actual",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        BalanceBridgeChart(
                            previousBalanceCents = report.previousBalanceCents,
                            incomeCents = report.totalIncomeCents,
                            expenseCents = report.totalExpenseCents,
                            currentBalanceCents = report.currentBalanceCents,
                            currencySymbol = sym
                        )
                    }
                }
            }

            // Comparative Income vs Expenses Bar Chart
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Evolución de ingresos y egresos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (report.period.type) {
                                PeriodType.MONTH -> "Comparativo de los últimos 6 meses"
                                PeriodType.YEAR -> "Distribución mensual del año"
                                PeriodType.QUARTER -> "Meses del trimestre"
                                PeriodType.WEEK -> "Movimientos diarios de la semana"
                                PeriodType.DAY -> "Comparativo de los últimos 6 días"
                                PeriodType.CUSTOM -> "Evolución dentro del rango"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        IncomeExpenseBarChart(
                            points = report.trendPoints,
                            currencySymbol = sym
                        )
                    }
                }
            }

            // Category Breakdown Donut Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Por categoría",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = !showIncomeCategories,
                                    onClick = { showIncomeCategories = false },
                                    label = { Text("Egresos") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ledger.expenseContainer,
                                        selectedLabelColor = ledger.expense
                                    )
                                )
                                FilterChip(
                                    selected = showIncomeCategories,
                                    onClick = { showIncomeCategories = true },
                                    label = { Text("Ingresos") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ledger.incomeContainer,
                                        selectedLabelColor = ledger.income
                                    )
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenCategories,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("reports_modify_categories_button")
                        ) {
                            Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Modificar categorías")
                        }

                        Spacer(Modifier.height(10.dp))

                        CategoryDonutBreakdown(
                            categories = if (showIncomeCategories) report.incomeByCategory else report.expenseByCategory,
                            totalCents = if (showIncomeCategories) report.totalIncomeCents else report.totalExpenseCents,
                            currencySymbol = sym,
                            isIncome = showIncomeCategories
                        )
                    }
                }
            }

            // Saved Reports History
            item {
                SectionHeaderRow(title = "Informes guardados (${state.savedReports.size})")
            }

            if (state.savedReports.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ledger.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Aún no tienes cierres guardados. Usa «Guardar cierre contable» para archivar el informe de este período.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items = state.savedReports, key = { it.id }) { saved ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedSavedReport = saved },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ledger.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = saved.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = Formatters.formatMoney(saved.currentBalanceCents, sym),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = LedgerMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${saved.periodLabel} · ${saved.transactionCount} mov. · ${Formatters.formatShortDate(saved.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Ant: ${Formatters.formatCompactMoney(saved.previousBalanceCents, sym)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+${Formatters.formatCompactMoney(saved.totalIncomeCents, sym)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                    color = ledger.income
                                )
                                Text(
                                    text = "-${Formatters.formatCompactMoney(saved.totalExpenseCents, sym)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                                    color = ledger.expense
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(78.dp)) }
        }
    }

    if (showSaveDialog) {
        SaveReportSnapshotDialog(
            report = report,
            onDismiss = { showSaveDialog = false },
            onSave = { title, notes ->
                onSaveReportSnapshot(title, notes)
                showSaveDialog = false
            }
        )
    }

    if (showRangePicker) {
        CustomRangePickerDialog(
            initialStartMillis = report.period.startMillis,
            initialEndInclusiveMillis = report.period.endExclusiveMillis - 86_400_000L,
            onDismiss = { showRangePicker = false },
            onConfirm = { start, end ->
                onSetCustomRange(start, end)
                showRangePicker = false
            }
        )
    }

    selectedSavedReport?.let { saved ->
        SavedReportDetailDialog(
            saved = saved,
            currencySymbol = sym,
            onDismiss = { selectedSavedReport = null },
            onShare = {
                ReportExporter.shareText(
                    context,
                    saved.title,
                    ReportExporter.buildSavedReportText(saved, state.settings.ledgerName, sym)
                )
            },
            onDelete = {
                onDeleteSavedReport(saved)
                selectedSavedReport = null
            }
        )
    }
}
