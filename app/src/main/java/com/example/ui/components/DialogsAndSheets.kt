package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountSettingsEntity
import com.example.data.local.SavedReportEntity
import com.example.domain.AccountingCatalog
import com.example.domain.CurrencyOption
import com.example.domain.FinancialReport
import com.example.domain.Formatters
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme

@Composable
fun InitialBalanceDialog(
    settings: AccountSettingsEntity,
    onDismiss: () -> Unit,
    onSave: (ledgerName: String, initialBalanceCents: Long) -> Unit
) {
    var ledgerName by remember { mutableStateOf(settings.ledgerName) }
    var balanceText by remember { mutableStateOf(Formatters.formatAmountInput(settings.initialBalanceCents)) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saldo inicial y libro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "El saldo inicial base es el punto de partida de tu contabilidad. Todos los movimientos anteriores al período se suman a este valor para calcular el Balance Anterior.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = ledgerName,
                    onValueChange = { ledgerName = it },
                    label = { Text("Nombre del libro o negocio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        error = null
                    },
                    label = { Text("Saldo inicial (${settings.currencySymbol})") },
                    placeholder = { Text("0.00") },
                    supportingText = error?.let { { Text(it) } } ?: { Text("Admite valores negativos si partes con saldo en contra.") },
                    isError = error != null,
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = LedgerMono),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("initial_balance_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = Formatters.parseAmountToCents(balanceText, allowNegative = true)
                    if (cents == null) {
                        error = "Ingresa un monto numérico válido"
                        return@Button
                    }
                    onSave(ledgerName.trim().ifEmpty { "Libro Principal" }, cents)
                },
                modifier = Modifier.testTag("confirm_initial_balance")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    currentCode: String,
    onDismiss: () -> Unit,
    onSelect: (CurrencyOption) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Seleccionar moneda", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            LazyColumn {
                items(AccountingCatalog.currencies) { option ->
                    val isSelected = option.code == currentCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = option.symbol,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = LedgerMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.padding(horizontal = 6.dp))
                            Text(
                                text = option.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Outlined.Check, contentDescription = "Seleccionada", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SaveReportSnapshotDialog(
    report: FinancialReport,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("Cierre ${report.period.label}") }
    var notes by remember { mutableStateOf("") }
    val ledger = SaldoClaroTheme.ledgerColors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar cierre contable") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Se guardará una copia fija de este informe para consultarla o compartirla cuando lo necesites.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance anterior", style = MaterialTheme.typography.bodySmall)
                    Text(
                        Formatters.formatMoney(report.previousBalanceCents, report.currencySymbol),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = LedgerMono)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ingresos / Egresos", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "+${Formatters.formatMoney(report.totalIncomeCents, report.currencySymbol)} / -${Formatters.formatMoney(report.totalExpenseCents, report.currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = LedgerMono),
                        color = ledger.income
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance actual", style = MaterialTheme.typography.labelLarge)
                    Text(
                        Formatters.formatMoney(report.currentBalanceCents, report.currencySymbol),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = LedgerMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título del informe") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("report_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim().ifEmpty { "Cierre ${report.period.label}" }, notes.trim()) },
                modifier = Modifier.testTag("confirm_save_report")
            ) {
                Text("Guardar cierre")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun SavedReportDetailDialog(
    saved: SavedReportEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val ledger = SaldoClaroTheme.ledgerColors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(saved.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Período: ${saved.periodLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Guardado el ${Formatters.formatDateTime(saved.createdAtMillis)} · ${saved.transactionCount} movimientos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                HorizontalDivider()
                StatementLineItem(
                    label = "Balance anterior",
                    amountText = Formatters.formatMoney(saved.previousBalanceCents, currencySymbol),
                    amountColor = MaterialTheme.colorScheme.onSurface
                )
                StatementLineItem(
                    label = "Total ingresos (+)",
                    amountText = Formatters.formatMoney(saved.totalIncomeCents, currencySymbol, showPlus = true),
                    amountColor = ledger.income
                )
                StatementLineItem(
                    label = "Total egresos (−)",
                    amountText = Formatters.formatMoney(-saved.totalExpenseCents, currencySymbol),
                    amountColor = ledger.expense
                )
                StatementLineItem(
                    label = "Resultado neto",
                    amountText = Formatters.formatMoney(saved.netChangeCents, currencySymbol, showPlus = true),
                    amountColor = if (saved.netChangeCents >= 0) ledger.income else ledger.expense,
                    isBold = true
                )
                HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.primary)
                StatementLineItem(
                    label = "Balance actual",
                    amountText = Formatters.formatMoney(saved.currentBalanceCents, currencySymbol),
                    amountColor = MaterialTheme.colorScheme.primary,
                    isBold = true
                )
                if (saved.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Observaciones: ${saved.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onShare) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).height(18.dp)
                    )
                    Text("Compartir")
                }
                Button(onClick = onDismiss) { Text("Cerrar") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = ledger.expense,
                    modifier = Modifier.padding(end = 4.dp).height(18.dp)
                )
                Text("Eliminar", color = ledger.expense)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRangePickerDialog(
    initialStartMillis: Long,
    initialEndInclusiveMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (startLocalDayMillis: Long, endLocalDayMillis: Long) -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = Formatters.localDayToUtcDatePickerMillis(initialStartMillis),
        initialSelectedEndDateMillis = Formatters.localDayToUtcDatePickerMillis(initialEndInclusiveMillis)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = state.selectedStartDateMillis
                    val end = state.selectedEndDateMillis ?: start
                    if (start != null && end != null) {
                        onConfirm(
                            Formatters.utcDatePickerMillisToLocalDay(start),
                            Formatters.utcDatePickerMillisToLocalDay(end)
                        )
                    } else {
                        onDismiss()
                    }
                },
                enabled = state.selectedStartDateMillis != null
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    "Rango de fechas del informe",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            },
            modifier = Modifier.height(480.dp)
        )
    }
}
