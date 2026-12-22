package com.example.domain

import com.example.data.local.TransactionEntity

enum class TransactionType(val code: String, val label: String) {
    INCOME("INCOME", "Ingreso"),
    EXPENSE("EXPENSE", "Egreso");

    companion object {
        fun fromCode(code: String): TransactionType =
            entries.firstOrNull { it.code == code } ?: EXPENSE
    }
}

enum class TransactionFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Egresos")
}

enum class PeriodType(val label: String) {
    DAY("Día"),
    WEEK("Semana"),
    MONTH("Mes"),
    QUARTER("Trimestre"),
    YEAR("Año"),
    CUSTOM("Rango")
}

data class PeriodRange(
    val type: PeriodType,
    val startMillis: Long,      // inclusive
    val endExclusiveMillis: Long, // exclusive
    val label: String
)

data class TransactionWithBalance(
    val entity: TransactionEntity,
    val runningBalanceCents: Long
)

data class CategorySummary(
    val category: String,
    val type: TransactionType,
    val amountCents: Long,
    val count: Int,
    val percentage: Float
)

data class DepartmentSummary(
    val department: String,
    val previousBalanceCents: Long,
    val incomeCents: Long,
    val expenseCents: Long,
    val netChangeCents: Long,
    val currentBalanceCents: Long,
    val transactionCount: Int
)

data class TrendPoint(
    val label: String,
    val incomeCents: Long,
    val expenseCents: Long,
    val closingBalanceCents: Long
)

data class FinancialReport(
    val ledgerName: String,
    val currencyCode: String,
    val currencySymbol: String,
    val period: PeriodRange,
    val departmentFilter: String? = null,
    val previousBalanceCents: Long,
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val netChangeCents: Long,
    val currentBalanceCents: Long,
    val entries: List<TransactionWithBalance>,
    val incomeByCategory: List<CategorySummary>,
    val expenseByCategory: List<CategorySummary>,
    val byDepartment: List<DepartmentSummary> = emptyList(),
    val trendPoints: List<TrendPoint>,
    val previousEntryCount: Int
)

data class HistoricalSummary(
    val totalTransactions: Int,
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val currentBalanceCents: Long,
    val firstDateMillis: Long?,
    val lastDateMillis: Long?
)

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

object AccountingCatalog {
    val incomeCategories = listOf(
        "Ventas",
        "Servicios",
        "Honorarios",
        "Salario",
        "Cobros de clientes",
        "Intereses",
        "Reembolsos",
        "Otros ingresos"
    )

    val expenseCategories = listOf(
        "Alquiler",
        "Servicios básicos",
        "Nómina",
        "Proveedores",
        "Inventario",
        "Alimentación",
        "Transporte",
        "Impuestos y tasas",
        "Mantenimiento",
        "Tecnología",
        "Publicidad",
        "Otros egresos"
    )

    val paymentMethods = listOf(
        "Efectivo",
        "Transferencia",
        "Tarjeta débito",
        "Tarjeta crédito",
        "Cheque",
        "Billetera digital"
    )

    val currencies = listOf(
        CurrencyOption("USD", "$", "Dólar estadounidense (USD)"),
        CurrencyOption("MXN", "$", "Peso mexicano (MXN)"),
        CurrencyOption("EUR", "€", "Euro (EUR)"),
        CurrencyOption("COP", "$", "Peso colombiano (COP)"),
        CurrencyOption("ARS", "$", "Peso argentino (ARS)"),
        CurrencyOption("CLP", "$", "Peso chileno (CLP)"),
        CurrencyOption("PEN", "S/", "Sol peruano (PEN)"),
        CurrencyOption("GTQ", "Q", "Quetzal guatemalteco (GTQ)"),
        CurrencyOption("CRC", "₡", "Colón costarricense (CRC)"),
        CurrencyOption("DOP", "RD$", "Peso dominicano (DOP)"),
        CurrencyOption("UYU", "\$U", "Peso uruguayo (UYU)"),
        CurrencyOption("BRL", "R$", "Real brasileño (BRL)"),
        CurrencyOption("GBP", "£", "Libra esterlina (GBP)")
    )

    fun categoriesFor(type: TransactionType): List<String> =
        if (type == TransactionType.INCOME) incomeCategories else expenseCategories
}
