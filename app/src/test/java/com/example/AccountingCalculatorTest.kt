package com.example

import com.example.data.local.AccountSettingsEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AccountingCalculator
import com.example.domain.Formatters
import com.example.domain.PeriodType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class AccountingCalculatorTest {

    private fun dateMillis(year: Int, month1Based: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month1Based - 1, day, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun carriesForwardPreviousBalanceAccuratelyAcrossPeriods() {
        val settings = AccountSettingsEntity(
            ledgerName = "Tienda Norte",
            currencyCode = "USD",
            currencySymbol = "$",
            initialBalanceCents = 100_000L // $1,000.00
        )
        val txs = listOf(
            // November 2026 (prior to December)
            TransactionEntity(
                id = 1, type = "INCOME", amountCents = 50_000L,
                title = "Venta Nov", category = "Ventas", paymentMethod = "Efectivo",
                dateMillis = dateMillis(2026, 11, 10)
            ),
            TransactionEntity(
                id = 2, type = "EXPENSE", amountCents = 20_000L,
                title = "Renta Nov", category = "Alquiler", paymentMethod = "Transferencia",
                dateMillis = dateMillis(2026, 11, 20)
            ),
            // December 2026 (selected period)
            TransactionEntity(
                id = 3, type = "INCOME", amountCents = 80_000L,
                title = "Venta Dic", category = "Ventas", paymentMethod = "Transferencia",
                dateMillis = dateMillis(2026, 12, 5)
            ),
            TransactionEntity(
                id = 4, type = "EXPENSE", amountCents = 35_050L,
                title = "Proveedores Dic", category = "Proveedores", paymentMethod = "Transferencia",
                dateMillis = dateMillis(2026, 12, 12)
            ),
            // January 2027 (after December — must NOT affect December)
            TransactionEntity(
                id = 5, type = "INCOME", amountCents = 99_000L,
                title = "Venta Ene", category = "Ventas", paymentMethod = "Efectivo",
                dateMillis = dateMillis(2027, 1, 3)
            )
        )

        val december = AccountingCalculator.buildPeriodRange(PeriodType.MONTH, dateMillis(2026, 12, 15))
        val report = AccountingCalculator.generateReport(txs, settings, december)

        // Initial $1,000 + Nov income $500 - Nov expense $200 = $1,300
        assertEquals(130_000L, report.previousBalanceCents)
        assertEquals(2, report.previousEntryCount)
        assertEquals(80_000L, report.totalIncomeCents)
        assertEquals(35_050L, report.totalExpenseCents)
        assertEquals(44_950L, report.netChangeCents)
        // Current balance = $1,300 + $800 - $350.50 = $1,749.50
        assertEquals(174_950L, report.currentBalanceCents)
        assertEquals(2, report.entries.size)

        // Verify running balances (entries list is newest-first)
        assertEquals(174_950L, report.entries[0].runningBalanceCents) // after expense
        assertEquals(210_000L, report.entries[1].runningBalanceCents) // after income
    }

    @Test
    fun parsesAmountsInCommonLocales() {
        assertEquals(125_050L, Formatters.parseAmountToCents("1250.50"))
        assertEquals(125_050L, Formatters.parseAmountToCents("1,250.50"))
        assertEquals(125_050L, Formatters.parseAmountToCents("1.250,50"))
        assertEquals(4_275L, Formatters.parseAmountToCents("42,75"))
        assertEquals(-50_000L, Formatters.parseAmountToCents("-500", allowNegative = true))
        assertNull(Formatters.parseAmountToCents("-500", allowNegative = false))
        assertNull(Formatters.parseAmountToCents("abc"))
    }

    @Test
    fun formatsMoneyWithExactSign() {
        assertEquals("$1,749.50", Formatters.formatMoney(174_950L, "$"))
        assertEquals("+$800.00", Formatters.formatMoney(80_000L, "$", showPlus = true))
        assertEquals("-$350.50", Formatters.formatMoney(-35_050L, "$"))
        assertEquals("$0.00", Formatters.formatMoney(0L, "$"))
    }

    @Test
    fun filtersReportAccuratelyByDepartment() {
        val settings = AccountSettingsEntity(initialBalanceCents = 500_000L)
        val txs = listOf(
            TransactionEntity(
                id = 1, type = "INCOME", amountCents = 100_000L,
                title = "Venta Norte", category = "Ventas", paymentMethod = "Efectivo",
                department = "Sucursal Norte", dateMillis = dateMillis(2026, 11, 15)
            ),
            TransactionEntity(
                id = 2, type = "INCOME", amountCents = 250_000L,
                title = "Venta Sur", category = "Ventas", paymentMethod = "Efectivo",
                department = "Sucursal Sur", dateMillis = dateMillis(2026, 11, 16)
            ),
            TransactionEntity(
                id = 3, type = "EXPENSE", amountCents = 30_000L,
                title = "Luz Norte", category = "Servicios básicos", paymentMethod = "Transferencia",
                department = "Sucursal Norte", dateMillis = dateMillis(2026, 12, 10)
            )
        )
        val dec = AccountingCalculator.buildPeriodRange(PeriodType.MONTH, dateMillis(2026, 12, 15))
        val northReport = AccountingCalculator.generateReport(txs, settings, dec, departmentFilter = "Sucursal Norte")

        assertEquals("Sucursal Norte", northReport.departmentFilter)
        assertEquals(100_000L, northReport.previousBalanceCents)
        assertEquals(0L, northReport.totalIncomeCents)
        assertEquals(30_000L, northReport.totalExpenseCents)
        assertEquals(70_000L, northReport.currentBalanceCents)
        assertEquals(1, northReport.entries.size)

        val fullReport = AccountingCalculator.generateReport(
            allTransactionsAsc = txs,
            settings = settings,
            period = dec,
            knownDepartments = listOf("Sucursal Norte", "Sucursal Sur", "Administración")
        )
        assertEquals(3, fullReport.byDepartment.size)
        val northRow = fullReport.byDepartment.first { it.department == "Sucursal Norte" }
        assertEquals(100_000L, northRow.previousBalanceCents)
        assertEquals(30_000L, northRow.expenseCents)
        assertEquals(70_000L, northRow.currentBalanceCents)
        val adminRow = fullReport.byDepartment.first { it.department == "Administración" }
        assertEquals(0L, adminRow.currentBalanceCents)
        assertEquals(0, adminRow.transactionCount)
    }
}
