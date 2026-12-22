package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CategorySummary
import com.example.domain.Formatters
import com.example.domain.TrendPoint
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.ExpenseChartPalette
import com.example.ui.theme.LedgerMono
import com.example.ui.theme.SaldoClaroTheme
import kotlin.math.abs
import kotlin.math.max

/**
 * Waterfall Reconciliation Chart visually bridging:
 * Balance Anterior -> + Ingresos -> − Egresos -> Balance Actual
 */
@Composable
fun BalanceBridgeChart(
    previousBalanceCents: Long,
    incomeCents: Long,
    expenseCents: Long,
    currentBalanceCents: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val ledger = SaldoClaroTheme.ledgerColors
    val barOutline = MaterialTheme.colorScheme.outline
    val prevColor = if (previousBalanceCents >= 0) ledger.previousBalance else ledger.expense
    val currColor = if (currentBalanceCents >= 0) MaterialTheme.colorScheme.primary else ledger.expense
    val incomeColor = ledger.income
    val expenseColor = ledger.expense

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 500),
        label = "bridge_anim"
    )

    val allLevels = listOf(
        0L,
        previousBalanceCents,
        previousBalanceCents + incomeCents,
        currentBalanceCents
    )
    val maxLevel = allLevels.maxOrNull() ?: 0L
    val minLevel = allLevels.minOrNull() ?: 0L
    val rawRange = (maxLevel - minLevel).toFloat()
    val effectiveRange = if (rawRange <= 0f) 100f else rawRange * 1.15f
    val baselineMin = if (rawRange <= 0f) -10f else minLevel - rawRange * 0.05f

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .padding(horizontal = 4.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / 4f
            val barW = (slotW * 0.56f).coerceAtMost(58.dp.toPx())
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val drawH = h - padTop - padBottom

            fun yOf(value: Long): Float {
                val frac = (value - baselineMin) / effectiveRange
                return (padTop + drawH * (1f - frac)).coerceIn(padTop, padTop + drawH)
            }

            val zeroY = yOf(0L)
            // Zero baseline dashed rule
            drawLine(
                color = barOutline,
                start = Offset(0f, zeroY),
                end = Offset(w, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            // 1. Balance Anterior
            val prevTop = minOf(yOf(previousBalanceCents), zeroY)
            val prevBot = maxOf(yOf(previousBalanceCents), zeroY)
            val prevHeight = max(4.dp.toPx(), (prevBot - prevTop) * animProgress)
            val x0 = slotW * 0.5f - barW / 2f
            val prevY = if (previousBalanceCents >= 0) prevBot - prevHeight else prevTop
            drawRoundRect(
                color = prevColor,
                topLeft = Offset(x0, prevY),
                size = Size(barW, prevHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )

            // Connector 1 -> 2
            val conn1Y = yOf(previousBalanceCents)
            drawLine(
                color = barOutline,
                start = Offset(x0 + barW + 2.dp.toPx(), conn1Y),
                end = Offset(slotW * 1.5f - barW / 2f - 2.dp.toPx(), conn1Y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )

            // 2. + Ingresos (rising from previousBalance)
            val incStart = previousBalanceCents
            val incEnd = previousBalanceCents + incomeCents
            val incTop = minOf(yOf(incStart), yOf(incEnd))
            val incBot = maxOf(yOf(incStart), yOf(incEnd))
            val incH = if (incomeCents == 0L) 3.dp.toPx() else max(4.dp.toPx(), (incBot - incTop) * animProgress)
            val x1 = slotW * 1.5f - barW / 2f
            drawRoundRect(
                color = incomeColor.copy(alpha = if (incomeCents == 0L) 0.35f else 1f),
                topLeft = Offset(x1, incBot - incH),
                size = Size(barW, incH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )

            // Connector 2 -> 3
            val conn2Y = yOf(incEnd)
            drawLine(
                color = barOutline,
                start = Offset(x1 + barW + 2.dp.toPx(), conn2Y),
                end = Offset(slotW * 2.5f - barW / 2f - 2.dp.toPx(), conn2Y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )

            // 3. - Egresos (dropping from previousBalance + income)
            val expStart = incEnd
            val expEnd = currentBalanceCents
            val expTop = minOf(yOf(expStart), yOf(expEnd))
            val expBot = maxOf(yOf(expStart), yOf(expEnd))
            val expH = if (expenseCents == 0L) 3.dp.toPx() else max(4.dp.toPx(), (expBot - expTop) * animProgress)
            val x2 = slotW * 2.5f - barW / 2f
            drawRoundRect(
                color = expenseColor.copy(alpha = if (expenseCents == 0L) 0.35f else 1f),
                topLeft = Offset(x2, expTop),
                size = Size(barW, expH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )

            // Connector 3 -> 4
            val conn3Y = yOf(expEnd)
            drawLine(
                color = barOutline,
                start = Offset(x2 + barW + 2.dp.toPx(), conn3Y),
                end = Offset(slotW * 3.5f - barW / 2f - 2.dp.toPx(), conn3Y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )

            // 4. Balance Actual
            val curTop = minOf(yOf(currentBalanceCents), zeroY)
            val curBot = maxOf(yOf(currentBalanceCents), zeroY)
            val curH = max(4.dp.toPx(), (curBot - curTop) * animProgress)
            val x3 = slotW * 3.5f - barW / 2f
            val curY = if (currentBalanceCents >= 0) curBot - curH else curTop
            drawRoundRect(
                color = currColor,
                topLeft = Offset(x3, curY),
                size = Size(barW, curH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            BridgeLabel(
                title = "Anterior",
                amount = Formatters.formatCompactMoney(previousBalanceCents, currencySymbol),
                color = prevColor,
                modifier = Modifier.weight(1f)
            )
            BridgeLabel(
                title = "+ Ingresos",
                amount = Formatters.formatCompactMoney(incomeCents, currencySymbol),
                color = incomeColor,
                modifier = Modifier.weight(1f)
            )
            BridgeLabel(
                title = "− Egresos",
                amount = Formatters.formatCompactMoney(expenseCents, currencySymbol),
                color = expenseColor,
                modifier = Modifier.weight(1f)
            )
            BridgeLabel(
                title = "Actual",
                amount = Formatters.formatCompactMoney(currentBalanceCents, currencySymbol),
                color = currColor,
                bold = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BridgeLabel(
    title: String,
    amount: String,
    color: Color,
    bold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = amount,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = LedgerMono,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Comparative Grouped Bar Chart for Income vs Expenses across trend buckets.
 */
@Composable
fun IncomeExpenseBarChart(
    points: List<TrendPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val ledger = SaldoClaroTheme.ledgerColors
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val incomeColor = ledger.income
    val expenseColor = ledger.expense

    val maxValue = max(
        1L,
        points.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 1L
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(incomeColor)
                )
                Spacer(Modifier.width(6.dp))
                Text("Ingresos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(14.dp))
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(expenseColor)
                )
                Spacer(Modifier.width(6.dp))
                Text("Egresos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "Máx. ${Formatters.formatCompactMoney(maxValue, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LedgerMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Sin datos suficientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val drawH = h - topPad - bottomPad

                // Horizontal guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + drawH * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.8.dp.toPx(),
                        pathEffect = if (frac > 0f) PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) else null
                    )
                }

                val slotW = w / points.size.toFloat()
                val barW = (slotW * 0.28f).coerceIn(5.dp.toPx(), 18.dp.toPx())
                val gap = 3.dp.toPx()

                points.forEachIndexed { idx, pt ->
                    val centerX = slotW * (idx + 0.5f)
                    val incFrac = pt.incomeCents.toFloat() / maxValue.toFloat()
                    val expFrac = pt.expenseCents.toFloat() / maxValue.toFloat()

                    val incH = if (pt.incomeCents == 0L) 2.dp.toPx() else max(4.dp.toPx(), drawH * incFrac)
                    val expH = if (pt.expenseCents == 0L) 2.dp.toPx() else max(4.dp.toPx(), drawH * expFrac)

                    drawRoundRect(
                        color = incomeColor.copy(alpha = if (pt.incomeCents == 0L) 0.22f else 1f),
                        topLeft = Offset(centerX - barW - gap / 2f, topPad + drawH - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = expenseColor.copy(alpha = if (pt.expenseCents == 0L) 0.22f else 1f),
                        topLeft = Offset(centerX + gap / 2f, topPad + drawH - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (points.size > 8) 9.sp else 10.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Category breakdown Donut Chart + clean tabular legend rows.
 */
@Composable
fun CategoryDonutBreakdown(
    categories: List<CategorySummary>,
    totalCents: Long,
    currencySymbol: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = if (isIncome) ChartPalette else ExpenseChartPalette
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryText = MaterialTheme.colorScheme.onSurface

    if (categories.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isIncome) "No hay ingresos en este período." else "No hay egresos en este período.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gap = if (categories.size > 1) 2.5f else 0f
                categories.forEachIndexed { idx, cat ->
                    val sweep = ((cat.percentage / 100f) * 360f) - gap
                    if (sweep > 0.5f) {
                        drawArc(
                            color = palette[idx % palette.size],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += (cat.percentage / 100f) * 360f
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isIncome) "Total ingresos" else "Total egresos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatMoney(abs(totalCents), currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LedgerMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryText
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        categories.forEachIndexed { idx, cat ->
            val dotColor = palette[idx % palette.size]
            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cat.category,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${cat.count} ${if (cat.count == 1) "movimiento" else "movimientos"} · ${Formatters.formatPercentage(cat.percentage)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.formatMoney(cat.amountCents, currencySymbol),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LedgerMono,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = primaryText
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((cat.percentage / 100f).coerceIn(0.02f, 1f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(dotColor)
                    )
                }
            }
        }
    }
}
