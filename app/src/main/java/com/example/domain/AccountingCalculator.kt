package com.example.domain

import com.example.data.local.AccountSettingsEntity
import com.example.data.local.TransactionEntity
import java.util.Calendar

object AccountingCalculator {

    fun buildPeriodRange(type: PeriodType, anchorMillis: Long): PeriodRange {
        val cal = Calendar.getInstance()
        cal.timeInMillis = Formatters.startOfDay(anchorMillis)

        return when (type) {
            PeriodType.DAY -> {
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_MONTH, 1)
                val end = cal.timeInMillis
                PeriodRange(type, start, end, Formatters.formatShortDate(start))
            }
            PeriodType.WEEK -> {
                cal.firstDayOfWeek = Calendar.MONDAY
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val diff = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
                cal.add(Calendar.DAY_OF_MONTH, diff)
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_MONTH, 7)
                val end = cal.timeInMillis
                val inclusiveEnd = end - 86_400_000L
                val label = "${Formatters.formatDayMonth(start)} – ${Formatters.formatDayMonth(inclusiveEnd)}"
                PeriodRange(type, start, end, label)
            }
            PeriodType.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                val end = cal.timeInMillis
                PeriodRange(type, start, end, Formatters.formatMonthYear(start))
            }
            PeriodType.QUARTER -> {
                val month = cal.get(Calendar.MONTH)
                val qIndex = month / 3
                cal.set(Calendar.MONTH, qIndex * 3)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = cal.timeInMillis
                val year = cal.get(Calendar.YEAR)
                cal.add(Calendar.MONTH, 3)
                val end = cal.timeInMillis
                PeriodRange(type, start, end, "T${qIndex + 1} $year")
            }
            PeriodType.YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = cal.timeInMillis
                val year = cal.get(Calendar.YEAR)
                cal.add(Calendar.YEAR, 1)
                val end = cal.timeInMillis
                PeriodRange(type, start, end, "Año $year")
            }
            PeriodType.CUSTOM -> {
                val end = cal.timeInMillis + 86_400_000L
                cal.add(Calendar.DAY_OF_MONTH, -29)
                val start = cal.timeInMillis
                val label = "${Formatters.formatDayMonth(start)} – ${Formatters.formatDayMonth(end - 86_400_000L)}"
                PeriodRange(type, start, end, label)
            }
        }
    }

    fun buildCustomRange(startDayMillis: Long, endDayMillis: Long): PeriodRange {
        val safeStart = Formatters.startOfDay(minOf(startDayMillis, endDayMillis))
        val safeEndInclusive = Formatters.startOfDay(maxOf(startDayMillis, endDayMillis))
        val cal = Calendar.getInstance()
        cal.timeInMillis = safeEndInclusive
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val endExclusive = cal.timeInMillis
        val label = if (safeStart == safeEndInclusive) {
            Formatters.formatShortDate(safeStart)
        } else {
            "${Formatters.formatShortDate(safeStart)} – ${Formatters.formatShortDate(safeEndInclusive)}"
        }
        return PeriodRange(PeriodType.CUSTOM, safeStart, endExclusive, label)
    }

    fun shiftPeriod(current: PeriodRange, delta: Int): PeriodRange {
        val cal = Calendar.getInstance()
        cal.timeInMillis = current.startMillis
        return when (current.type) {
            PeriodType.DAY -> {
                cal.add(Calendar.DAY_OF_MONTH, delta)
                buildPeriodRange(PeriodType.DAY, cal.timeInMillis)
            }
            PeriodType.WEEK -> {
                cal.add(Calendar.DAY_OF_MONTH, delta * 7)
                buildPeriodRange(PeriodType.WEEK, cal.timeInMillis)
            }
            PeriodType.MONTH -> {
                cal.add(Calendar.MONTH, delta)
                buildPeriodRange(PeriodType.MONTH, cal.timeInMillis)
            }
            PeriodType.QUARTER -> {
                cal.add(Calendar.MONTH, delta * 3)
                buildPeriodRange(PeriodType.QUARTER, cal.timeInMillis)
            }
            PeriodType.YEAR -> {
                cal.add(Calendar.YEAR, delta)
                buildPeriodRange(PeriodType.YEAR, cal.timeInMillis)
            }
            PeriodType.CUSTOM -> {
                val durationDays = maxOf(1L, (current.endExclusiveMillis - current.startMillis) / 86_400_000L).toInt()
                cal.add(Calendar.DAY_OF_MONTH, delta * durationDays)
                val newStart = cal.timeInMillis
                cal.add(Calendar.DAY_OF_MONTH, durationDays - 1)
                buildCustomRange(newStart, cal.timeInMillis)
            }
        }
    }

    /**
     * Generates a complete financial report with exact carried-forward Previous Balance
     * (initialBalance + all prior net transactions) and Current Balance.
     * Expects [allTransactionsAsc] ordered ascending by dateMillis, createdAtMillis, id.
     */
    fun generateReport(
        allTransactionsAsc: List<TransactionEntity>,
        settings: AccountSettingsEntity,
        period: PeriodRange,
        departmentFilter: String? = null,
        knownDepartments: List<String> = emptyList()
    ): FinancialReport {
        val scopedTransactions = if (departmentFilter.isNullOrBlank()) {
            allTransactionsAsc
        } else {
            allTransactionsAsc.filter { it.department == departmentFilter }
        }
        val baseBalance = if (departmentFilter.isNullOrBlank()) settings.initialBalanceCents else 0L

        var previousBalance = baseBalance
        var previousCount = 0
        var totalIncome = 0L
        var totalExpense = 0L

        val periodEntities = mutableListOf<TransactionEntity>()

        for (tx in scopedTransactions) {
            val signedAmount = if (tx.type == TransactionType.INCOME.code) tx.amountCents else -tx.amountCents
            if (tx.dateMillis < period.startMillis) {
                previousBalance += signedAmount
                previousCount++
            } else if (tx.dateMillis < period.endExclusiveMillis) {
                periodEntities.add(tx)
                if (tx.type == TransactionType.INCOME.code) {
                    totalIncome += tx.amountCents
                } else {
                    totalExpense += tx.amountCents
                }
            }
        }

        // Compute running balance chronologically
        var running = previousBalance
        val entriesWithBalance = periodEntities.map { tx ->
            val signedAmount = if (tx.type == TransactionType.INCOME.code) tx.amountCents else -tx.amountCents
            running += signedAmount
            TransactionWithBalance(entity = tx, runningBalanceCents = running)
        }

        val netChange = totalIncome - totalExpense
        val currentBalance = previousBalance + netChange

        val incomeByCategory = buildCategorySummaries(periodEntities, TransactionType.INCOME, totalIncome)
        val expenseByCategory = buildCategorySummaries(periodEntities, TransactionType.EXPENSE, totalExpense)
        val byDepartment = buildDepartmentSummaries(
            scopedTransactions = scopedTransactions,
            period = period,
            knownDepartments = if (departmentFilter.isNullOrBlank()) knownDepartments else listOf(departmentFilter)
        )
        val trendPoints = buildTrendPoints(scopedTransactions, baseBalance, period)

        return FinancialReport(
            ledgerName = settings.ledgerName,
            currencyCode = settings.currencyCode,
            currencySymbol = settings.currencySymbol,
            period = period,
            departmentFilter = departmentFilter?.takeIf { it.isNotBlank() },
            previousBalanceCents = previousBalance,
            totalIncomeCents = totalIncome,
            totalExpenseCents = totalExpense,
            netChangeCents = netChange,
            currentBalanceCents = currentBalance,
            entries = entriesWithBalance.reversed(), // newest first for UI display
            incomeByCategory = incomeByCategory,
            expenseByCategory = expenseByCategory,
            byDepartment = byDepartment,
            trendPoints = trendPoints,
            previousEntryCount = previousCount
        )
    }

    private fun buildDepartmentSummaries(
        scopedTransactions: List<TransactionEntity>,
        period: PeriodRange,
        knownDepartments: List<String>
    ): List<DepartmentSummary> {
        val grouped = scopedTransactions.groupBy { it.department.trim().ifBlank { "General" } }
        val names = linkedSetOf<String>()
        names.addAll(knownDepartments.map { it.trim() }.filter { it.isNotEmpty() })
        names.addAll(grouped.keys)

        return names.map { deptName ->
            val txs = grouped[deptName].orEmpty()
            var prevBal = 0L
            var income = 0L
            var expense = 0L
            var count = 0
            for (tx in txs) {
                val signed = if (tx.type == TransactionType.INCOME.code) tx.amountCents else -tx.amountCents
                if (tx.dateMillis < period.startMillis) {
                    prevBal += signed
                } else if (tx.dateMillis < period.endExclusiveMillis) {
                    count++
                    if (tx.type == TransactionType.INCOME.code) income += tx.amountCents
                    else expense += tx.amountCents
                }
            }
            val net = income - expense
            DepartmentSummary(
                department = deptName,
                previousBalanceCents = prevBal,
                incomeCents = income,
                expenseCents = expense,
                netChangeCents = net,
                currentBalanceCents = prevBal + net,
                transactionCount = count
            )
        }.sortedWith(
            compareByDescending<DepartmentSummary> { it.incomeCents + it.expenseCents }
                .thenByDescending { it.transactionCount }
                .thenBy { it.department.lowercase() }
        )
    }

    private fun buildCategorySummaries(
        periodEntities: List<TransactionEntity>,
        type: TransactionType,
        totalCents: Long
    ): List<CategorySummary> {
        return periodEntities
            .filter { it.type == type.code }
            .groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountCents }
                val pct = if (totalCents > 0L) (sum.toFloat() / totalCents.toFloat()) * 100f else 0f
                CategorySummary(
                    category = cat,
                    type = type,
                    amountCents = sum,
                    count = list.size,
                    percentage = pct
                )
            }
            .sortedByDescending { it.amountCents }
    }

    /**
     * Builds 6 comparable trend buckets ending on the current period (for Month/Quarter/Year/Week/Day/Custom).
     */
    private fun buildTrendPoints(
        allTransactionsAsc: List<TransactionEntity>,
        initialBalanceCents: Long,
        period: PeriodRange
    ): List<TrendPoint> {
        val buckets = mutableListOf<PeriodRange>()
        when (period.type) {
            PeriodType.YEAR -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = period.startMillis
                for (m in 0..11) {
                    cal.set(Calendar.MONTH, m)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    val start = cal.timeInMillis
                    val endCal = cal.clone() as Calendar
                    endCal.add(Calendar.MONTH, 1)
                    buckets.add(
                        PeriodRange(
                            PeriodType.MONTH,
                            start,
                            endCal.timeInMillis,
                            Formatters.formatShortMonth(start)
                        )
                    )
                }
            }
            PeriodType.QUARTER -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = period.startMillis
                for (i in 0..2) {
                    val start = cal.timeInMillis
                    val endCal = cal.clone() as Calendar
                    endCal.add(Calendar.MONTH, 1)
                    buckets.add(
                        PeriodRange(
                            PeriodType.MONTH,
                            start,
                            endCal.timeInMillis,
                            Formatters.formatShortMonth(start)
                        )
                    )
                    cal.add(Calendar.MONTH, 1)
                }
            }
            PeriodType.MONTH -> {
                // Show 6-month trend ending with the selected month for meaningful context
                for (offset in -5..0) {
                    val p = shiftPeriod(period, offset)
                    buckets.add(p.copy(label = Formatters.formatShortMonth(p.startMillis)))
                }
            }
            PeriodType.WEEK -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = period.startMillis
                val dayNames = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
                for (i in 0..6) {
                    val start = cal.timeInMillis
                    val end = start + 86_400_000L
                    buckets.add(PeriodRange(PeriodType.DAY, start, end, dayNames[i]))
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            PeriodType.DAY -> {
                for (offset in -5..0) {
                    val p = shiftPeriod(period, offset)
                    buckets.add(p.copy(label = Formatters.formatDayMonth(p.startMillis)))
                }
            }
            PeriodType.CUSTOM -> {
                val totalDays = maxOf(1L, (period.endExclusiveMillis - period.startMillis) / 86_400_000L)
                val stepCount = minOf(6, totalDays.toInt())
                val bucketDays = maxOf(1L, (totalDays + stepCount - 1) / stepCount)
                var cursor = period.startMillis
                while (cursor < period.endExclusiveMillis) {
                    val next = minOf(period.endExclusiveMillis, cursor + bucketDays * 86_400_000L)
                    buckets.add(
                        PeriodRange(
                            PeriodType.CUSTOM,
                            cursor,
                            next,
                            Formatters.formatDayMonth(cursor)
                        )
                    )
                    cursor = next
                }
            }
        }

        return buckets.map { bucket ->
            var income = 0L
            var expense = 0L
            var closing = initialBalanceCents
            for (tx in allTransactionsAsc) {
                val signed = if (tx.type == TransactionType.INCOME.code) tx.amountCents else -tx.amountCents
                if (tx.dateMillis < bucket.endExclusiveMillis) {
                    closing += signed
                }
                if (tx.dateMillis >= bucket.startMillis && tx.dateMillis < bucket.endExclusiveMillis) {
                    if (tx.type == TransactionType.INCOME.code) income += tx.amountCents
                    else expense += tx.amountCents
                }
            }
            TrendPoint(
                label = bucket.label,
                incomeCents = income,
                expenseCents = expense,
                closingBalanceCents = closing
            )
        }
    }

    fun calculateHistoricalSummary(
        allTransactionsAsc: List<TransactionEntity>,
        initialBalanceCents: Long
    ): HistoricalSummary {
        var totalIncome = 0L
        var totalExpense = 0L
        for (tx in allTransactionsAsc) {
            if (tx.type == TransactionType.INCOME.code) totalIncome += tx.amountCents
            else totalExpense += tx.amountCents
        }
        return HistoricalSummary(
            totalTransactions = allTransactionsAsc.size,
            totalIncomeCents = totalIncome,
            totalExpenseCents = totalExpense,
            currentBalanceCents = initialBalanceCents + totalIncome - totalExpense,
            firstDateMillis = allTransactionsAsc.firstOrNull()?.dateMillis,
            lastDateMillis = allTransactionsAsc.lastOrNull()?.dateMillis
        )
    }
}
