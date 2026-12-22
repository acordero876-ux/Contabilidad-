package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Formatters
import com.example.ui.SaldoClaroUiState
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.StatementLineItem
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme

@Composable
fun SettingsScreen(
    state: SaldoClaroUiState,
    onOpenInitialBalance: () -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenCategories: () -> Unit,
    onSelectCurrency: (com.example.domain.CurrencyOption) -> Unit,
    onResetAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ledger = SaldoClaroTheme.ledgerColors
    val sym = state.settings.currencySymbol
    val hist = state.historicalSummary

    var showCurrencySheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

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
            item {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Editorial Ledger Banner Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ledger_header_1797798381763),
                        contentDescription = stringResource(R.string.cd_header_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = state.settings.ledgerName,
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Moneda: ${state.settings.currencyCode} ($sym) · Saldo inicial: ${Formatters.formatMoney(state.settings.initialBalanceCents, sym)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDDEAE5)
                        )
                    }
                }
            }

            // Configuration options
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "Nombre del libro y saldo inicial",
                            subtitle = Formatters.formatMoney(state.settings.initialBalanceCents, sym),
                            onClick = onOpenInitialBalance,
                            modifier = Modifier.testTag("settings_initial_balance_row")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = ledger.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.AttachMoney,
                            title = "Moneda",
                            subtitle = "${state.settings.currencyCode} ($sym)",
                            onClick = { showCurrencySheet = true },
                            modifier = Modifier.testTag("settings_currency_row")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = ledger.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.Apartment,
                            title = "Departamentos",
                            subtitle = if (state.departments.isEmpty()) "Agregar departamentos" else "${state.departments.size} registrados",
                            onClick = onOpenDepartments,
                            modifier = Modifier.testTag("settings_departments_row")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = ledger.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.Category,
                            title = "Modificar categorías",
                            subtitle = "${state.categories.size} categorías activas",
                            onClick = onOpenCategories,
                            modifier = Modifier.testTag("settings_categories_row")
                        )
                    }
                }
            }

            // Historical Totals Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Resumen histórico general",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hist.firstDateMillis != null && hist.lastDateMillis != null) {
                                "Desde ${Formatters.formatShortDate(hist.firstDateMillis)} hasta ${Formatters.formatShortDate(hist.lastDateMillis)}"
                            } else {
                                "Sin movimientos registrados todavía"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = ledger.cardBorder)
                        StatementLineItem(
                            label = "Total de movimientos",
                            amountText = "${hist.totalTransactions}",
                            amountColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatementLineItem(
                            label = "Saldo inicial base",
                            amountText = Formatters.formatMoney(state.settings.initialBalanceCents, sym),
                            amountColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatementLineItem(
                            label = "Ingresos acumulados (+)",
                            amountText = Formatters.formatMoney(hist.totalIncomeCents, sym, showPlus = true),
                            amountColor = ledger.income
                        )
                        StatementLineItem(
                            label = "Egresos acumulados (−)",
                            amountText = Formatters.formatMoney(-hist.totalExpenseCents, sym),
                            amountColor = ledger.expense
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 1.2.dp, color = MaterialTheme.colorScheme.primary)
                        StatementLineItem(
                            label = "Balance general actual",
                            amountText = Formatters.formatMoney(hist.currentBalanceCents, sym),
                            amountColor = MaterialTheme.colorScheme.primary,
                            isBold = true
                        )
                    }
                }
            }

            // Local Storage Info
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Almacenamiento local",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tus movimientos e informes se guardan de forma privada en este dispositivo. Exporta tus cierres en PDF o CSV desde la pestaña Informes para conservar copias de respaldo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // How balances work card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "¿Cómo se calculan los balances?",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Balance Anterior = Saldo inicial + todos los ingresos y egresos previos al inicio del período.\nBalance Actual = Balance Anterior + Ingresos del período − Egresos del período.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = LedgerMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Danger Zone: Reset all data
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showResetConfirm = true }
                        .testTag("reset_all_data_row"),
                    shape = RoundedCornerShape(16.dp),
                    color = ledger.expenseContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ledger.expense.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = ledger.expense
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Borrar todos los registros",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ledger.expense
                            )
                            Text(
                                text = "Elimina movimientos, cierres guardados y reinicia el saldo inicial a 0.00.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(78.dp)) }
        }
    }

    if (showCurrencySheet) {
        CurrencyPickerSheet(
            currentCode = state.settings.currencyCode,
            onDismiss = { showCurrencySheet = false },
            onSelect = {
                onSelectCurrency(it)
                showCurrencySheet = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("¿Borrar todos los datos?") },
            text = {
                Text("Esta acción eliminará permanentemente los ${hist.totalTransactions} movimientos y ${state.savedReports.size} informes guardados en este dispositivo.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    }
                ) {
                    Text("Sí, borrar todo", color = ledger.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = LedgerMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
