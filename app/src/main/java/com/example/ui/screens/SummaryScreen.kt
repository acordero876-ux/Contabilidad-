package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.Formatters
import com.example.domain.TransactionType
import com.example.ui.SaldoClaroUiState
import com.example.ui.components.BalanceBridgeChart
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.PeriodNavigatorBar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TransactionLedgerRow
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme
import kotlin.math.abs

@Composable
fun SummaryScreen(
    state: SaldoClaroUiState,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpCurrentPeriod: () -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenInitialBalance: () -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenCategories: () -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = state.report
    val sym = report.currencySymbol
    val ledger = SaldoClaroTheme.ledgerColors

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
            // Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SaldoClaro",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${state.settings.ledgerName} · ${state.settings.currencyCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ledger.cardBorder)
                    ) {
                        IconButton(
                            onClick = onOpenInitialBalance,
                            modifier = Modifier.testTag("edit_initial_balance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_configure_book),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Period Navigator
            item {
                PeriodNavigatorBar(
                    periodLabel = report.period.label,
                    onPrev = onPrevPeriod,
                    onNext = onNextPeriod,
                    onLabelClick = onJumpCurrentPeriod
                )
            }

            // Hero Balance Card (Previous Balance -> Income / Expenses -> Current Balance)
            item {
                HeroBalanceCard(
                    previousBalanceCents = report.previousBalanceCents,
                    incomeCents = report.totalIncomeCents,
                    expenseCents = report.totalExpenseCents,
                    netChangeCents = report.netChangeCents,
                    currentBalanceCents = report.currentBalanceCents,
                    currencySymbol = sym,
                    periodLabel = report.period.label,
                    onCardClick = onNavigateToReports
                )
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Outlined.Add,
                        label = "Ingreso",
                        containerColor = ledger.incomeContainer,
                        contentColor = ledger.income,
                        onClick = { onAddTransaction(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f).testTag("quick_add_income")
                    )
                    QuickActionButton(
                        icon = Icons.Outlined.Remove,
                        label = "Egreso",
                        containerColor = ledger.expenseContainer,
                        contentColor = ledger.expense,
                        onClick = { onAddTransaction(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f).testTag("quick_add_expense")
                    )
                    QuickActionButton(
                        icon = Icons.Outlined.Assessment,
                        label = "Informe",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onNavigateToReports,
                        modifier = Modifier.weight(1f).testTag("quick_open_report")
                    )
                }
            }

            // Explicit buttons to add departments & modify categories
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDepartments,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ledger.cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_department_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apartment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.departments.isEmpty()) "Agregar depto." else "Deptos. (${state.departments.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenCategories,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ledger.cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("modify_categories_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Category,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Categorías",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Balance Bridge Waterfall Card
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
                            Column {
                                Text(
                                    text = "Puente de balance",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Cómo evoluciona el saldo del período",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (report.netChangeCents >= 0) ledger.incomeContainer else ledger.expenseContainer
                            ) {
                                Text(
                                    text = Formatters.formatMoney(report.netChangeCents, sym, showPlus = true),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = LedgerMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (report.netChangeCents >= 0) ledger.income else ledger.expense,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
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

            // Recent Movements Section
            item {
                SectionHeaderRow(
                    title = "Movimientos recientes",
                    actionLabel = if (report.entries.isNotEmpty()) stringResource(R.string.action_see_all) else null,
                    onAction = if (report.entries.isNotEmpty()) onNavigateToLedger else null
                )
            }

            if (report.entries.isEmpty()) {
                item {
                    EmptyLedgerCard(
                        title = if (state.historicalSummary.totalTransactions == 0) {
                            "Tu libro está listo"
                        } else {
                            "Sin movimientos en ${report.period.label}"
                        },
                        subtitle = if (state.historicalSummary.totalTransactions == 0) {
                            "Configura tu saldo inicial o registra tu primer ingreso o egreso para generar informes automáticos."
                        } else {
                            "El balance anterior (${Formatters.formatMoney(report.previousBalanceCents, sym)}) se mantiene arrastrado hasta el cierre de este período."
                        },
                        primaryActionLabel = stringResource(R.string.action_new_entry),
                        onPrimaryAction = { onAddTransaction(TransactionType.INCOME) },
                        secondaryActionLabel = if (state.historicalSummary.totalTransactions == 0) {
                            stringResource(R.string.action_set_initial_balance)
                        } else null,
                        onSecondaryAction = if (state.historicalSummary.totalTransactions == 0) {
                            onOpenInitialBalance
                        } else null
                    )
                }
            } else {
                items(
                    items = report.entries.take(5),
                    key = { it.entity.id }
                ) { item ->
                    TransactionLedgerRow(
                        item = item,
                        currencySymbol = sym,
                        onClick = { onEditTransaction(item.entity) }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    previousBalanceCents: Long,
    incomeCents: Long,
    expenseCents: Long,
    netChangeCents: Long,
    currentBalanceCents: Long,
    currencySymbol: String,
    periodLabel: String,
    onCardClick: () -> Unit
) {
    val ledger = SaldoClaroTheme.ledgerColors
    val gradient = Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .clickable(onClick = onCardClick)
            .testTag("hero_balance_card")
    ) {
        // Subtle ruled architectural ledger lines in background
        Canvas(modifier = Modifier.matchParentSize()) {
            val lineCol = Color.White.copy(alpha = 0.06f)
            val step = 28.dp.toPx()
            var y = step
            while (y < size.height) {
                drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            drawCircle(
                color = ledger.goldAccent.copy(alpha = 0.12f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BALANCE ACTUAL",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = ledger.onHeroMuted
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    val deltaText = if (previousBalanceCents != 0L) {
                        val pct = (netChangeCents.toFloat() / abs(previousBalanceCents).toFloat()) * 100f
                        "${if (pct >= 0) "+" else ""}${String.format(java.util.Locale.US, "%.1f%%", pct)}"
                    } else if (netChangeCents >= 0) {
                        "Positivo"
                    } else {
                        "Déficit"
                    }
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = LedgerMono,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ledger.goldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = Formatters.formatMoney(currentBalanceCents, currencySymbol),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = LedgerMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = (-0.8).sp
                ),
                color = ledger.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Al cierre de $periodLabel · Resultado neto ${Formatters.formatMoney(netChangeCents, currencySymbol, showPlus = true)}",
                style = MaterialTheme.typography.bodySmall,
                color = ledger.onHeroMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(18.dp))

            // 3-column mini reconciliation bar inside hero card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.10f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroMetricColumn(
                        label = "Anterior",
                        value = Formatters.formatMoney(previousBalanceCents, currencySymbol),
                        valueColor = ledger.onHero,
                        icon = null,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    HeroMetricColumn(
                        label = "Ingresos",
                        value = Formatters.formatMoney(incomeCents, currencySymbol),
                        valueColor = Color(0xFF8FF0C8),
                        icon = Icons.Outlined.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    HeroMetricColumn(
                        label = "Egresos",
                        value = Formatters.formatMoney(expenseCents, currencySymbol),
                        valueColor = Color(0xFFFFAEA5),
                        icon = Icons.Outlined.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    icon: ImageVector?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SaldoClaroTheme.ledgerColors.onHeroMuted,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = LedgerMono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
