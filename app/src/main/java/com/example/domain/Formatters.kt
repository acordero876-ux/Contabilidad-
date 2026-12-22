package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val spanishLocale: Locale = Locale.forLanguageTag("es-ES")

    fun formatMoney(cents: Long, symbol: String, showPlus: Boolean = false): String {
        val isNegative = cents < 0
        val absValue = abs(cents) / 100.0
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val df = DecimalFormat("#,##0.00", symbols)
        val formatted = df.format(absValue)
        return when {
            isNegative -> "-$symbol$formatted"
            showPlus && cents > 0 -> "+$symbol$formatted"
            else -> "$symbol$formatted"
        }
    }

    fun formatCompactMoney(cents: Long, symbol: String): String {
        val isNegative = cents < 0
        val absVal = abs(cents) / 100.0
        val sign = if (isNegative) "-" else ""
        return when {
            absVal >= 1_000_000.0 -> "$sign$symbol${String.format(Locale.US, "%.1fM", absVal / 1_000_000.0)}"
            absVal >= 1_000.0 -> "$sign$symbol${String.format(Locale.US, "%.1fk", absVal / 1_000.0)}"
            else -> "$sign$symbol${String.format(Locale.US, "%.0f", absVal)}"
        }
    }

    fun formatAmountInput(cents: Long): String {
        val absVal = abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        return "$sign${String.format(Locale.US, "%.2f", absVal)}"
    }

    /**
     * Parses a user-entered monetary string (accepts both '.' and ',' as decimal separator).
     * Returns null if invalid.
     */
    fun parseAmountToCents(raw: String, allowNegative: Boolean = false): Long? {
        val trimmed = raw.trim().replace(" ", "")
        if (trimmed.isEmpty()) return null
        val isNegative = trimmed.startsWith("-")
        if (isNegative && !allowNegative) return null
        val unsigned = trimmed.removePrefix("-").removePrefix("+")
        if (unsigned.isEmpty()) return null

        // Normalize decimal separator cleanly
        val lastDot = unsigned.lastIndexOf('.')
        val lastComma = unsigned.lastIndexOf(',')
        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastDot > lastComma) {
                    unsigned.replace(",", "")
                } else {
                    unsigned.replace(".", "").replace(",", ".")
                }
            }
            lastComma >= 0 -> {
                val afterComma = unsigned.substring(lastComma + 1)
                if (afterComma.length in 1..2) {
                    unsigned.replace(",", ".")
                } else {
                    unsigned.replace(",", "")
                }
            }
            else -> unsigned
        }

        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value < java.math.BigDecimal.ZERO) return null
        val cents = try {
            value.multiply(java.math.BigDecimal(100))
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: ArithmeticException) {
            return null
        }
        return if (isNegative) -cents else cents
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", spanishLocale)
        return sdf.format(Date(millis)).replace(".", "")
    }

    fun formatDayHeader(millis: Long): String {
        val todayStart = startOfDay(System.currentTimeMillis())
        val entryDay = startOfDay(millis)
        val diffDays = ((todayStart - entryDay) / 86_400_000L).toInt()
        val full = SimpleDateFormat("EEEE, d 'de' MMMM", spanishLocale)
            .format(Date(millis))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
        return when (diffDays) {
            0 -> "Hoy · $full"
            1 -> "Ayer · $full"
            else -> full
        }
    }

    fun formatMonthYear(millis: Long): String {
        val sdf = SimpleDateFormat("MMMM yyyy", spanishLocale)
        return sdf.format(Date(millis))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    fun formatShortMonth(millis: Long): String {
        val sdf = SimpleDateFormat("MMM", spanishLocale)
        return sdf.format(Date(millis)).replace(".", "")
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    fun formatDayMonth(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM", spanishLocale)
        return sdf.format(Date(millis)).replace(".", "")
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", spanishLocale)
        return sdf.format(Date(millis))
    }

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Converts a UTC midnight date millis from Material 3 DatePicker into local start-of-day millis.
     */
    fun utcDatePickerMillisToLocalDay(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utcCal.timeInMillis = utcMillis
        val localCal = Calendar.getInstance()
        localCal.set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        localCal.set(Calendar.MILLISECOND, 0)
        return localCal.timeInMillis
    }

    fun localDayToUtcDatePickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance()
        localCal.timeInMillis = localMillis
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utcCal.clear()
        utcCal.set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
        return utcCal.timeInMillis
    }

    fun formatPercentage(value: Float): String =
        String.format(Locale.US, "%.1f%%", value)
}
