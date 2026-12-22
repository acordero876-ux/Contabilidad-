package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.DepartmentEntity
import com.example.domain.TransactionType
import com.example.ui.theme.SaldoClaroTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentsManagerSheet(
    departments: List<DepartmentEntity>,
    onAddDepartment: (name: String, notes: String) -> Unit,
    onUpdateDepartment: (existing: DepartmentEntity, newName: String, newNotes: String) -> Unit,
    onDeleteDepartment: (DepartmentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledger = SaldoClaroTheme.ledgerColors

    var newName by remember { mutableStateOf("") }
    var newNotes by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var editingDept by remember { mutableStateOf<DepartmentEntity?>(null) }
    var deletingDept by remember { mutableStateOf<DepartmentEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Departamentos",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Organiza tus ingresos, egresos e informes por área, sucursal o proyecto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            // Inline add department form
            OutlinedTextField(
                value = newName,
                onValueChange = {
                    newName = it
                    inputError = null
                },
                label = { Text("Nombre del departamento") },
                placeholder = { Text("Ej. Ventas, Administración, Sucursal Centro") },
                singleLine = true,
                isError = inputError != null,
                supportingText = inputError?.let { { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("department_name_input")
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = newNotes,
                onValueChange = { newNotes = it },
                label = { Text("Descripción (opcional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("department_notes_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val clean = newName.trim()
                    if (clean.isEmpty()) {
                        inputError = "Ingresa un nombre válido"
                        return@Button
                    }
                    if (departments.any { it.name.equals(clean, ignoreCase = true) }) {
                        inputError = "Ya existe un departamento con ese nombre"
                        return@Button
                    }
                    onAddDepartment(clean, newNotes.trim())
                    newName = ""
                    newNotes = ""
                    inputError = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_add_department_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Agregar departamento")
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Registrados (${departments.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            if (departments.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ledger.cardBorder)
                ) {
                    Text(
                        text = "Aún no has creado departamentos. Los movimientos sin departamento aparecen como «General».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(departments, key = { it.id }) { dept ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, ledger.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Apartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dept.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (dept.notes.isNotBlank()) {
                                        Text(
                                            text = dept.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { editingDept = dept },
                                    modifier = Modifier.testTag("edit_department_${dept.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Editar departamento ${dept.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingDept = dept },
                                    modifier = Modifier.testTag("delete_department_${dept.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Eliminar departamento ${dept.name}",
                                        tint = ledger.expense,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingDept?.let { dept ->
        var editName by remember(dept.id) { mutableStateOf(dept.name) }
        var editNotes by remember(dept.id) { mutableStateOf(dept.notes) }
        var editError by remember(dept.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingDept = null },
            title = { Text("Editar departamento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = {
                            editName = it
                            editError = null
                        },
                        label = { Text("Nombre") },
                        singleLine = true,
                        isError = editError != null,
                        supportingText = editError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Descripción (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Si cambias el nombre, se actualizará también en los movimientos existentes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = editName.trim()
                        if (clean.isEmpty()) {
                            editError = "Ingresa un nombre válido"
                            return@Button
                        }
                        val duplicate = departments.any {
                            it.id != dept.id && it.name.equals(clean, ignoreCase = true)
                        }
                        if (duplicate) {
                            editError = "Ya existe otro departamento con ese nombre"
                            return@Button
                        }
                        onUpdateDepartment(dept, clean, editNotes.trim())
                        editingDept = null
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingDept = null }) { Text("Cancelar") }
            }
        )
    }

    deletingDept?.let { dept ->
        AlertDialog(
            onDismissRequest = { deletingDept = null },
            title = { Text("¿Eliminar departamento?") },
            text = {
                Text("Se eliminará «${dept.name}» de la lista. Los movimientos ya registrados conservarán su etiqueta histórica.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDepartment(dept)
                        deletingDept = null
                    }
                ) {
                    Text("Eliminar", color = ledger.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDept = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesManagerSheet(
    categories: List<CategoryEntity>,
    initialType: TransactionType = TransactionType.EXPENSE,
    onAddCategory: (name: String, type: TransactionType) -> Unit,
    onRenameCategory: (existing: CategoryEntity, newName: String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledger = SaldoClaroTheme.ledgerColors

    var selectedType by remember { mutableStateOf(initialType) }
    var newCategoryName by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType.code }
    }
    val accentColor = if (selectedType == TransactionType.INCOME) ledger.income else ledger.expense
    val accentBg = if (selectedType == TransactionType.INCOME) ledger.incomeContainer else ledger.expenseContainer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Modificar categorías",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Agrega, renombra o elimina categorías de ingresos y egresos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            // Type segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(TransactionType.INCOME, TransactionType.EXPENSE).forEach { option ->
                    val isSelected = selectedType == option
                    val optColor = if (option == TransactionType.INCOME) ledger.income else ledger.expense
                    val optBg = if (option == TransactionType.INCOME) ledger.incomeContainer else ledger.expenseContainer
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedType = option
                                inputError = null
                            }
                            .testTag("manage_cat_tab_${option.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) optBg else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) optColor else ledger.cardBorder
                        )
                    ) {
                        Text(
                            text = if (option == TransactionType.INCOME) "Ingresos" else "Egresos",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) optColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Add new category row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = {
                        newCategoryName = it
                        inputError = null
                    },
                    label = {
                        Text(
                            if (selectedType == TransactionType.INCOME) "Nueva categoría de ingreso"
                            else "Nueva categoría de egreso"
                        )
                    },
                    singleLine = true,
                    isError = inputError != null,
                    supportingText = inputError?.let { { Text(it) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_category_name_input")
                )
                Button(
                    onClick = {
                        val clean = newCategoryName.trim()
                        if (clean.isEmpty()) {
                            inputError = "Escribe un nombre"
                            return@Button
                        }
                        if (filteredCategories.any { it.name.equals(clean, ignoreCase = true) }) {
                            inputError = "Ya existe"
                            return@Button
                        }
                        onAddCategory(clean, selectedType)
                        newCategoryName = ""
                        inputError = null
                    },
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .height(52.dp)
                        .testTag("confirm_add_category_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Agregar categoría")
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "${if (selectedType == TransactionType.INCOME) "Categorías de ingresos" else "Categorías de egresos"} (${filteredCategories.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredCategories, key = { it.id }) { cat ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ledger.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accentBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconForCategory(cat.name, selectedType),
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { editingCategory = cat },
                                modifier = Modifier.testTag("edit_category_${cat.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Renombrar categoría ${cat.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { deletingCategory = cat },
                                enabled = filteredCategories.size > 1,
                                modifier = Modifier.testTag("delete_category_${cat.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar categoría ${cat.name}",
                                    tint = if (filteredCategories.size > 1) ledger.expense else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingCategory?.let { cat ->
        var editedName by remember(cat.id) { mutableStateOf(cat.name) }
        var editError by remember(cat.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("Renombrar categoría") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = {
                            editedName = it
                            editError = null
                        },
                        label = { Text("Nuevo nombre") },
                        singleLine = true,
                        isError = editError != null,
                        supportingText = editError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("rename_category_input")
                    )
                    Text(
                        "Los movimientos ya registrados con «${cat.name}» se actualizarán automáticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = editedName.trim()
                        if (clean.isEmpty()) {
                            editError = "Ingresa un nombre válido"
                            return@Button
                        }
                        val duplicate = filteredCategories.any {
                            it.id != cat.id && it.name.equals(clean, ignoreCase = true)
                        }
                        if (duplicate) {
                            editError = "Ya existe una categoría con ese nombre"
                            return@Button
                        }
                        onRenameCategory(cat, clean)
                        editingCategory = null
                    },
                    modifier = Modifier.testTag("confirm_rename_category_button")
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("Cancelar") }
            }
        )
    }

    deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("¿Eliminar categoría?") },
            text = {
                Text("Se eliminará «${cat.name}» de las opciones disponibles. Los movimientos anteriores mantendrán su etiqueta original.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(cat)
                        deletingCategory = null
                    }
                ) {
                    Text("Eliminar", color = ledger.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text("Cancelar") }
            }
        )
    }
}
