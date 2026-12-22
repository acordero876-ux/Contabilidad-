package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.Formatters
import com.example.domain.TransactionFilter
import com.example.domain.TransactionType
import com.example.ui.SaldoClaroUiState
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.PeriodNavigatorBar
import com.example.ui.components.TransactionLedgerRow
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme

@Composable
fun LedgerScreen(
    state: SaldoClaroUiState,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpCurrentPeriod: () -> Unit,
    onFilterChange: (TransactionFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val report = state.report
    val sym = report.currencySymbol
    val ledger = SaldoClaroTheme.ledgerColors

    val filteredEntries = remember(report.entries, state.filter, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        report.entries.filter { item ->
            val tx = item.entity
            val matchesType = when (state.filter) {
                TransactionFilter.ALL -> true
                TransactionFilter.INCOME -> tx.type == TransactionType.INCOME.code
                TransactionFilter.EXPENSE -> tx.type == TransactionType.EXPENSE.code
            }
            val matchesQuery = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.department.lowercase().contains(q) ||
                tx.paymentMethod.lowercase().contains(q) ||
                tx.reference.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q)
            matchesType && matchesQuery
        }
    }

    val groupedByDay = remember(filteredEntries) {
        filteredEntries.groupBy { Formatters.startOfDay(it.entity.dateMillis) }
            .toSortedMap(compareByDescending { it })
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Movimientos",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                PeriodNavigatorBar(
                    periodLabel = report.period.label,
                    onPrev = onPrevPeriod,
                    onNext = onNextPeriod,
                    onLabelClick = onJumpCurrentPeriod
                )
            }

            // Compact Balance Carryover Strip
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactStat("Anterior", Formatters.formatMoney(report.previousBalanceCents, sym), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        CompactStat("Ingresos", Formatters.formatMoney(report.totalIncomeCents, sym), ledger.income, Modifier.weight(1f))
                        CompactStat("Egresos", Formatters.formatMoney(report.totalExpenseCents, sym), ledger.expense, Modifier.weight(1f))
                        CompactStat("Actual", Formatters.formatMoney(report.currentBalanceCents, sym), MaterialTheme.colorScheme.primary, Modifier.weight(1f), bold = true)
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Buscar por concepto, categoría o comprobante") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (state.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ledger_search_input")
                )
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionFilter.entries.forEach { filter ->
                        val selected = state.filter == filter
                        val chipBg = when (filter) {
                            TransactionFilter.INCOME -> ledger.incomeContainer
                            TransactionFilter.EXPENSE -> ledger.expenseContainer
                            TransactionFilter.ALL -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val chipFg = when (filter) {
                            TransactionFilter.INCOME -> ledger.income
                            TransactionFilter.EXPENSE -> ledger.expense
                            TransactionFilter.ALL -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipBg,
                                selectedLabelColor = chipFg
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (groupedByDay.isEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    EmptyLedgerCard(
                        title = if (state.searchQuery.isNotBlank() || state.filter != TransactionFilter.ALL) {
                            "Sin resultados"
                        } else {
                            "Sin movimientos en ${report.period.label}"
                        },
                        subtitle = if (state.searchQuery.isNotBlank() || state.filter != TransactionFilter.ALL) {
                            "Prueba cambiando el filtro o limpiando la búsqueda."
                        } else {
                            "Cada ingreso o egreso que registres mostrará su saldo acumulado línea por línea."
                        },
                        primaryActionLabel = if (state.filter == TransactionFilter.EXPENSE) {
                            stringResource(R.string.action_new_expense)
                        } else {
                            stringResource(R.string.action_new_income)
                        },
                        onPrimaryAction = {
                            onAddTransaction(
                                if (state.filter == TransactionFilter.EXPENSE) TransactionType.EXPENSE
                                else TransactionType.INCOME
                            )
                        }
                    )
                }
            } else {
                groupedByDay.forEach { (dayMillis, itemsForDay) ->
                    val dayNet = itemsForDay.sumOf {
                        if (it.entity.type == TransactionType.INCOME.code) it.entity.amountCents
                        else -it.entity.amountCents
                    }
                    item(key = "day_header_$dayMillis") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatDayHeader(dayMillis),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = Formatters.formatMoney(dayNet, sym, showPlus = true),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = LedgerMono,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (dayNet >= 0) ledger.income else ledger.expense
                            )
                        }
                    }

                    items(items = itemsForDay, key = { it.entity.id }) { item ->
                        TransactionLedgerRow(
                            item = item,
                            currencySymbol = sym,
                            onClick = { onEditTransaction(item.entity) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(78.dp)) }
        }
    }
}

@Composable
private fun CompactStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = LedgerMono,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 10.5.sp
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
