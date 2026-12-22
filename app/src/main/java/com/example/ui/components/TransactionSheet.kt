package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.DepartmentEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AccountingCatalog
import com.example.domain.Formatters
import com.example.domain.TransactionType
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    initialTransaction: TransactionEntity?,
    defaultType: TransactionType,
    defaultDateMillis: Long,
    currencySymbol: String,
    categories: List<CategoryEntity>,
    departments: List<DepartmentEntity>,
    onOpenDepartmentsManager: () -> Unit,
    onOpenCategoriesManager: (TransactionType) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialTransaction != null

    var type by remember {
        mutableStateOf(initialTransaction?.let { TransactionType.fromCode(it.type) } ?: defaultType)
    }

    val availableCategories = remember(categories, type) {
        val dbNames = categories.filter { it.type == type.code }.map { it.name }
        dbNames.ifEmpty { AccountingCatalog.categoriesFor(type) }
    }

    var amountText by remember {
        mutableStateOf(initialTransaction?.let { Formatters.formatAmountInput(it.amountCents) } ?: "")
    }
    var title by remember { mutableStateOf(initialTransaction?.title ?: "") }
    var category by remember {
        mutableStateOf(
            initialTransaction?.category ?: availableCategories.first()
        )
    }
    var department by remember {
        mutableStateOf(initialTransaction?.department ?: "")
    }
    var paymentMethod by remember {
        mutableStateOf(initialTransaction?.paymentMethod ?: AccountingCatalog.paymentMethods.first())
    }
    var reference by remember { mutableStateOf(initialTransaction?.reference ?: "") }
    var notes by remember { mutableStateOf(initialTransaction?.notes ?: "") }
    var dateMillis by remember {
        mutableLongStateOf(initialTransaction?.dateMillis ?: Formatters.startOfDay(defaultDateMillis))
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val ledger = SaldoClaroTheme.ledgerColors
    val accentColor = if (type == TransactionType.INCOME) ledger.income else ledger.expense

    // Ensure selected category stays valid if renamed/edited
    val displayedCategories = remember(availableCategories, category) {
        if (category.isNotBlank() && category !in availableCategories) {
            listOf(category) + availableCategories
        } else {
            availableCategories
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Editar movimiento" else "Nuevo movimiento",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isEditing && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar movimiento",
                            tint = ledger.expense
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Type segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(TransactionType.INCOME, TransactionType.EXPENSE).forEach { option ->
                    val selected = option == type
                    val optColor = if (option == TransactionType.INCOME) ledger.income else ledger.expense
                    val optBg = if (option == TransactionType.INCOME) ledger.incomeContainer else ledger.expenseContainer
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (type != option) {
                                    type = option
                                    val nextAvailable = categories
                                        .filter { it.type == option.code }
                                        .map { it.name }
                                        .ifEmpty { AccountingCatalog.categoriesFor(option) }
                                    if (category !in nextAvailable) category = nextAvailable.first()
                                }
                            }
                            .testTag(if (option == TransactionType.INCOME) "type_income_tab" else "type_expense_tab"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) optBg else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) optColor else ledger.cardBorder
                        )
                    ) {
                        Text(
                            text = if (option == TransactionType.INCOME) "+ Ingreso" else "− Egreso",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) optColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Amount input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    amountError = null
                },
                label = { Text("Importe ($currencySymbol)") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        currencySymbol,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = LedgerMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LedgerMono,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input")
            )

            Spacer(Modifier.height(8.dp))

            // Concept / Title
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Concepto o descripción") },
                placeholder = {
                    Text(if (type == TransactionType.INCOME) "Ej. Venta de mercadería" else "Ej. Pago de alquiler")
                },
                singleLine = true,
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("title_input")
            )

            Spacer(Modifier.height(10.dp))

            // Date selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true }
                    .testTag("date_picker_field"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, ledger.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Seleccionar fecha",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Fecha contable",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            Formatters.formatShortDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        "Cambiar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Category header + inline modify button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Categoría",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = { onOpenCategoriesManager(type) },
                    modifier = Modifier.testTag("editor_manage_categories_button")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Modificar")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        leadingIcon = {
                            Icon(
                                imageVector = iconForCategory(cat, type),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (type == TransactionType.INCOME) ledger.incomeContainer else ledger.expenseContainer,
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Department header + inline add button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Departamento",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onOpenDepartmentsManager,
                    modifier = Modifier.testTag("editor_add_department_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Agregar")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = department.isBlank(),
                    onClick = { department = "" },
                    label = { Text("General") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Apartment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                departments.forEach { dept ->
                    FilterChip(
                        selected = department == dept.name,
                        onClick = { department = dept.name },
                        label = { Text(dept.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Apartment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "Método de pago",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountingCatalog.paymentMethods.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text("Comprobante / factura (opcional)") },
                leadingIcon = { Icon(Icons.Outlined.Tag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas (opcional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    val cents = Formatters.parseAmountToCents(amountText, allowNegative = false)
                    var valid = true
                    if (cents == null || cents <= 0L) {
                        amountError = "Ingresa un importe mayor a 0.00"
                        valid = false
                    }
                    if (title.trim().isEmpty()) {
                        titleError = "Ingresa el concepto del movimiento"
                        valid = false
                    }
                    if (!valid || cents == null) return@Button

                    val result = TransactionEntity(
                        id = initialTransaction?.id ?: 0L,
                        type = type.code,
                        amountCents = cents,
                        title = title.trim(),
                        category = category,
                        paymentMethod = paymentMethod,
                        department = department.trim(),
                        reference = reference.trim(),
                        notes = notes.trim(),
                        dateMillis = Formatters.startOfDay(dateMillis),
                        createdAtMillis = initialTransaction?.createdAtMillis ?: System.currentTimeMillis()
                    )
                    onSave(result)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button"),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text(
                    if (isEditing) "Guardar cambios" else if (type == TransactionType.INCOME) "Registrar ingreso" else "Registrar egreso",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.localDayToUtcDatePickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let {
                            dateMillis = Formatters.utcDatePickerMillisToLocalDay(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    if (showDeleteConfirm && initialTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar movimiento?") },
            text = {
                Text("Se eliminará «${initialTransaction.title}» y se recalcularán el balance anterior y actual automáticamente.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialTransaction.id)
                    }
                ) {
                    Text("Eliminar", color = ledger.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
