package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.SavedReportEntity
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeFileName(base: String): String {
        return base.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(48)
            .ifEmpty { "informe_saldoclaro" }
    }

    fun buildTextSummary(report: FinancialReport): String {
        val sym = report.currencySymbol
        val sb = StringBuilder()
        sb.appendLine("INFORME CONTABLE — ${report.ledgerName.uppercase()}")
        if (!report.departmentFilter.isNullOrBlank()) {
            sb.appendLine("Departamento: ${report.departmentFilter}")
        }
        sb.appendLine("Período: ${report.period.label}")
        sb.appendLine("Generado: ${Formatters.formatDateTime(System.currentTimeMillis())}")
        sb.appendLine("────────────────────────────────")
        sb.appendLine("Balance anterior:   ${Formatters.formatMoney(report.previousBalanceCents, sym)}")
        sb.appendLine("Total ingresos (+): ${Formatters.formatMoney(report.totalIncomeCents, sym)}")
        sb.appendLine("Total egresos (−):  ${Formatters.formatMoney(report.totalExpenseCents, sym)}")
        sb.appendLine("Resultado neto (=): ${Formatters.formatMoney(report.netChangeCents, sym, showPlus = true)}")
        sb.appendLine("────────────────────────────────")
        sb.appendLine("BALANCE ACTUAL:     ${Formatters.formatMoney(report.currentBalanceCents, sym)}")
        sb.appendLine("Movimientos en el período: ${report.entries.size}")

        if (report.byDepartment.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("TOTALES POR DEPARTAMENTO:")
            report.byDepartment.forEach { d ->
                sb.appendLine(
                    "• ${d.department} (${d.transactionCount} mov.): Ant ${Formatters.formatMoney(d.previousBalanceCents, sym)} | +${Formatters.formatMoney(d.incomeCents, sym)} | −${Formatters.formatMoney(d.expenseCents, sym)} | Total ${Formatters.formatMoney(d.currentBalanceCents, sym)}"
                )
            }
            if (report.byDepartment.size > 1) {
                val sumCurrent = report.byDepartment.sumOf { it.currentBalanceCents }
                sb.appendLine("Total departamentos: ${Formatters.formatMoney(sumCurrent, sym)}")
            }
        }

        if (report.incomeByCategory.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("INGRESOS POR CATEGORÍA:")
            report.incomeByCategory.forEach {
                sb.appendLine("• ${it.category}: ${Formatters.formatMoney(it.amountCents, sym)} (${Formatters.formatPercentage(it.percentage)})")
            }
        }
        if (report.expenseByCategory.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("EGRESOS POR CATEGORÍA:")
            report.expenseByCategory.forEach {
                sb.appendLine("• ${it.category}: ${Formatters.formatMoney(it.amountCents, sym)} (${Formatters.formatPercentage(it.percentage)})")
            }
        }
        return sb.toString()
    }

    fun buildSavedReportText(report: SavedReportEntity, ledgerName: String, symbol: String): String {
        return buildString {
            appendLine("CIERRE CONTABLE GUARDADO — ${report.title}")
            appendLine("Libro: $ledgerName")
            appendLine("Período: ${report.periodLabel}")
            appendLine("Fecha de cierre: ${Formatters.formatDateTime(report.createdAtMillis)}")
            appendLine("────────────────────────────────")
            appendLine("Balance anterior:   ${Formatters.formatMoney(report.previousBalanceCents, symbol)}")
            appendLine("Total ingresos (+): ${Formatters.formatMoney(report.totalIncomeCents, symbol)}")
            appendLine("Total egresos (−):  ${Formatters.formatMoney(report.totalExpenseCents, symbol)}")
            appendLine("Resultado neto (=): ${Formatters.formatMoney(report.netChangeCents, symbol, showPlus = true)}")
            appendLine("────────────────────────────────")
            appendLine("BALANCE ACTUAL:     ${Formatters.formatMoney(report.currentBalanceCents, symbol)}")
            appendLine("Movimientos incluidos: ${report.transactionCount}")
            if (report.notes.isNotBlank()) {
                appendLine()
                appendLine("Notas: ${report.notes}")
            }
        }
    }

    fun shareText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir informe"))
    }

    fun exportAndShareCsv(context: Context, report: FinancialReport): Result<File> = runCatching {
        val fileName = "${safeFileName("saldoclaro_${report.period.label}")}.csv"
        val file = File(reportsDir(context), fileName)
        val sym = report.currencySymbol

        val content = buildString {
            // UTF-8 BOM for proper accent handling in Excel
            append('\uFEFF')
            appendLine("Informe Contable SaldoClaro;${csvEscape(report.ledgerName)}")
            if (!report.departmentFilter.isNullOrBlank()) {
                appendLine("Departamento;${csvEscape(report.departmentFilter)}")
            }
            appendLine("Periodo;${csvEscape(report.period.label)}")
            appendLine("Moneda;${report.currencyCode}")
            appendLine("Generado;${Formatters.formatDateTime(System.currentTimeMillis())}")
            appendLine()
            appendLine("RESUMEN DE BALANCES;Monto")
            appendLine("Balance anterior;${Formatters.formatAmountInput(report.previousBalanceCents)}")
            appendLine("Total ingresos;${Formatters.formatAmountInput(report.totalIncomeCents)}")
            appendLine("Total egresos;${Formatters.formatAmountInput(report.totalExpenseCents)}")
            appendLine("Resultado neto;${Formatters.formatAmountInput(report.netChangeCents)}")
            appendLine("Balance actual;${Formatters.formatAmountInput(report.currentBalanceCents)}")
            if (report.byDepartment.isNotEmpty()) {
                appendLine()
                appendLine("RESUMEN POR DEPARTAMENTO ($sym)")
                appendLine("Departamento;Movimientos;Balance anterior;Ingresos;Egresos;Resultado neto;Total actual")
                report.byDepartment.forEach { d ->
                    appendLine(
                        listOf(
                            csvEscape(d.department),
                            d.transactionCount.toString(),
                            Formatters.formatAmountInput(d.previousBalanceCents),
                            Formatters.formatAmountInput(d.incomeCents),
                            Formatters.formatAmountInput(d.expenseCents),
                            Formatters.formatAmountInput(d.netChangeCents),
                            Formatters.formatAmountInput(d.currentBalanceCents)
                        ).joinToString(";")
                    )
                }
                if (report.byDepartment.size > 1) {
                    appendLine(
                        listOf(
                            csvEscape("TOTAL DEPARTAMENTOS"),
                            report.byDepartment.sumOf { it.transactionCount }.toString(),
                            Formatters.formatAmountInput(report.byDepartment.sumOf { it.previousBalanceCents }),
                            Formatters.formatAmountInput(report.byDepartment.sumOf { it.incomeCents }),
                            Formatters.formatAmountInput(report.byDepartment.sumOf { it.expenseCents }),
                            Formatters.formatAmountInput(report.byDepartment.sumOf { it.netChangeCents }),
                            Formatters.formatAmountInput(report.byDepartment.sumOf { it.currentBalanceCents })
                        ).joinToString(";")
                    )
                }
            }
            appendLine()
            appendLine("DETALLE DE MOVIMIENTOS ($sym)")
            appendLine("Fecha;Tipo;Concepto;Categoria;Departamento;Metodo de pago;Comprobante;Ingreso;Egreso;Saldo acumulado;Notas")
            // Print chronologically so running balance reads naturally top to bottom
            report.entries.asReversed().forEach { item ->
                val tx = item.entity
                val isIncome = tx.type == TransactionType.INCOME.code
                val incomeCol = if (isIncome) Formatters.formatAmountInput(tx.amountCents) else ""
                val expenseCol = if (!isIncome) Formatters.formatAmountInput(tx.amountCents) else ""
                appendLine(
                    listOf(
                        Formatters.formatShortDate(tx.dateMillis),
                        if (isIncome) "Ingreso" else "Egreso",
                        csvEscape(tx.title),
                        csvEscape(tx.category),
                        csvEscape(tx.department.ifBlank { "General" }),
                        csvEscape(tx.paymentMethod),
                        csvEscape(tx.reference),
                        incomeCol,
                        expenseCol,
                        Formatters.formatAmountInput(item.runningBalanceCents),
                        csvEscape(tx.notes)
                    ).joinToString(";")
                )
            }
        }

        FileOutputStream(file).use { it.write(content.toByteArray(Charsets.UTF_8)) }
        shareFile(context, file, "text/csv", "Informe CSV — ${report.period.label}")
        file
    }

    fun exportAndSharePdf(context: Context, report: FinancialReport): Result<File> = runCatching {
        val fileName = "${safeFileName("informe_${report.period.label}")}.pdf"
        val file = File(reportsDir(context), fileName)

        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 40f
        val contentWidth = pageWidth - margin * 2f

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val emerald = Color.parseColor("#0E3B35")
        val jade = Color.parseColor("#1B6B5F")
        val ink = Color.parseColor("#161B1A")
        val muted = Color.parseColor("#5C6664")
        val incomeColor = Color.parseColor("#0D7A56")
        val expenseColor = Color.parseColor("#C03A2B")
        val lineColor = Color.parseColor("#DFDBD2")
        val creamBg = Color.parseColor("#F4F1EB")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8EBE5")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        val monoBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = 1f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        fun drawFooter(c: Canvas, num: Int) {
            val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 8f
            }
            c.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, linePaint)
            c.drawText(
                "SaldoClaro · ${report.ledgerName} · ${report.period.label}",
                margin,
                pageHeight - 22f,
                fPaint
            )
            fPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Página $num", pageWidth - margin, pageHeight - 22f, fPaint)
        }

        fun startNextPage(): Float {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            return 48f
        }

        // Top editorial banner
        fillPaint.color = emerald
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, fillPaint)
        fillPaint.color = jade
        canvas.drawRect(0f, 92f, pageWidth.toFloat(), 96f, fillPaint)

        canvas.drawText("Informe de Ingresos, Egresos y Balances", margin, 44f, titlePaint)
        val deptSegment = if (!report.departmentFilter.isNullOrBlank()) "  ·  Depto: ${report.departmentFilter}" else ""
        canvas.drawText(
            "${report.ledgerName}$deptSegment  ·  Período: ${report.period.label}  ·  ${report.currencyCode}",
            margin,
            66f,
            subtitlePaint
        )
        canvas.drawText(
            "Emitido el ${Formatters.formatDateTime(System.currentTimeMillis())}",
            margin,
            81f,
            subtitlePaint
        )

        var y = 128f
        val sym = report.currencySymbol

        // Summary Reconciliation Card
        canvas.drawText("ESTADO DE RESULTADOS Y CONCILIACIÓN DE BALANCE", margin, y, sectionPaint)
        y += 12f
        val boxRect = RectF(margin, y, pageWidth - margin, y + 132f)
        fillPaint.color = creamBg
        canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
        y += 24f

        fun drawSummaryRow(label: String, value: String, valueColor: Int = ink, bold: Boolean = false) {
            val lPaint = if (bold) bodyBoldPaint else bodyPaint
            val vPaint = (if (bold) monoBoldPaint else monoPaint).apply { color = valueColor }
            canvas.drawText(label, margin + 16f, y, lPaint)
            canvas.drawText(value, pageWidth - margin - 16f, y, vPaint)
            y += 21f
        }

        drawSummaryRow(
            "Balance anterior (al inicio del período)",
            Formatters.formatMoney(report.previousBalanceCents, sym),
            ink,
            false
        )
        drawSummaryRow(
            "Total ingresos del período (+)",
            Formatters.formatMoney(report.totalIncomeCents, sym, showPlus = true),
            incomeColor,
            false
        )
        drawSummaryRow(
            "Total egresos del período (−)",
            Formatters.formatMoney(-report.totalExpenseCents, sym),
            expenseColor,
            false
        )
        drawSummaryRow(
            "Resultado neto del período (=)",
            Formatters.formatMoney(report.netChangeCents, sym, showPlus = true),
            if (report.netChangeCents >= 0) incomeColor else expenseColor,
            true
        )

        // Double ledger divider
        linePaint.strokeWidth = 1.2f
        linePaint.color = emerald
        canvas.drawLine(margin + 14f, y - 8f, pageWidth - margin - 14f, y - 8f, linePaint)
        canvas.drawLine(margin + 14f, y - 5f, pageWidth - margin - 14f, y - 5f, linePaint)
        linePaint.strokeWidth = 1f
        linePaint.color = lineColor
        y += 10f

        drawSummaryRow(
            "BALANCE ACTUAL (AL CIERRE DEL PERÍODO)",
            Formatters.formatMoney(report.currentBalanceCents, sym),
            emerald,
            true
        )

        y += 24f

        // Per-department breakdown table
        if (report.byDepartment.isNotEmpty()) {
            canvas.drawText("RESUMEN POR DEPARTAMENTO", margin, y, sectionPaint)
            y += 12f
            val dColDept = margin + 4f
            val dColPrevRight = margin + 235f
            val dColIncRight = margin + 325f
            val dColExpRight = margin + 418f
            val dColCurRight = pageWidth - margin - 4f

            fillPaint.color = emerald
            canvas.drawRect(margin, y, pageWidth - margin, y + 19f, fillPaint)
            val dhPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("Departamento", dColDept, y + 13f, dhPaint)
            dhPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Anterior", dColPrevRight, y + 13f, dhPaint)
            canvas.drawText("Ingresos", dColIncRight, y + 13f, dhPaint)
            canvas.drawText("Egresos", dColExpRight, y + 13f, dhPaint)
            canvas.drawText("Actual", dColCurRight, y + 13f, dhPaint)
            y += 20f

            report.byDepartment.forEachIndexed { idx, d ->
                if (y > pageHeight - 62f) {
                    y = startNextPage()
                }
                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAF9F6")
                    canvas.drawRect(margin, y, pageWidth - margin, y + 17f, fillPaint)
                }
                bodyPaint.color = ink
                bodyPaint.textSize = 8.4f
                canvas.drawText(d.department.take(24), dColDept, y + 12f, bodyPaint)
                monoPaint.textSize = 8.2f
                monoPaint.color = ink
                canvas.drawText(Formatters.formatMoney(d.previousBalanceCents, sym), dColPrevRight, y + 12f, monoPaint)
                monoPaint.color = incomeColor
                canvas.drawText(Formatters.formatMoney(d.incomeCents, sym), dColIncRight, y + 12f, monoPaint)
                monoPaint.color = expenseColor
                canvas.drawText(Formatters.formatMoney(d.expenseCents, sym), dColExpRight, y + 12f, monoPaint)
                monoPaint.color = emerald
                canvas.drawText(Formatters.formatMoney(d.currentBalanceCents, sym), dColCurRight, y + 12f, monoPaint)
                y += 17f
            }
            if (report.byDepartment.size > 1) {
                if (y > pageHeight - 62f) {
                    y = startNextPage()
                }
                fillPaint.color = creamBg
                canvas.drawRect(margin, y, pageWidth - margin, y + 19f, fillPaint)
                linePaint.color = emerald
                linePaint.strokeWidth = 1.2f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                linePaint.strokeWidth = 1f
                linePaint.color = lineColor
                bodyBoldPaint.color = emerald
                bodyBoldPaint.textSize = 8.4f
                canvas.drawText("TOTAL DEPARTAMENTOS", dColDept, y + 13f, bodyBoldPaint)
                monoBoldPaint.textSize = 8.2f
                monoBoldPaint.color = ink
                canvas.drawText(Formatters.formatMoney(report.byDepartment.sumOf { it.previousBalanceCents }, sym), dColPrevRight, y + 13f, monoBoldPaint)
                monoBoldPaint.color = incomeColor
                canvas.drawText(Formatters.formatMoney(report.byDepartment.sumOf { it.incomeCents }, sym), dColIncRight, y + 13f, monoBoldPaint)
                monoBoldPaint.color = expenseColor
                canvas.drawText(Formatters.formatMoney(report.byDepartment.sumOf { it.expenseCents }, sym), dColExpRight, y + 13f, monoBoldPaint)
                monoBoldPaint.color = emerald
                canvas.drawText(Formatters.formatMoney(report.byDepartment.sumOf { it.currentBalanceCents }, sym), dColCurRight, y + 13f, monoBoldPaint)
                bodyBoldPaint.color = ink
                y += 20f
            }
            monoPaint.color = ink
            y += 18f
        }

        // Category breakdowns side by side
        if (report.incomeByCategory.isNotEmpty() || report.expenseByCategory.isNotEmpty()) {
            if (y > pageHeight - 130f) {
                y = startNextPage()
            }
            canvas.drawText("DESGLOSE POR CATEGORÍA", margin, y, sectionPaint)
            y += 16f
            val colMid = margin + contentWidth / 2f
            val leftStart = y
            var ly = leftStart
            var ry = leftStart

            bodyBoldPaint.color = incomeColor
            canvas.drawText("Ingresos", margin, ly, bodyBoldPaint)
            ly += 14f
            if (report.incomeByCategory.isEmpty()) {
                bodyPaint.color = muted
                canvas.drawText("Sin ingresos en el período", margin, ly, bodyPaint)
                ly += 14f
            } else {
                report.incomeByCategory.take(6).forEach { cat ->
                    bodyPaint.color = ink
                    canvas.drawText(cat.category.take(22), margin, ly, bodyPaint)
                    monoPaint.color = incomeColor
                    canvas.drawText(
                        "${Formatters.formatMoney(cat.amountCents, sym)} (${Formatters.formatPercentage(cat.percentage)})",
                        colMid - 14f,
                        ly,
                        monoPaint
                    )
                    ly += 14f
                }
            }

            bodyBoldPaint.color = expenseColor
            canvas.drawText("Egresos", colMid + 8f, ry, bodyBoldPaint)
            ry += 14f
            if (report.expenseByCategory.isEmpty()) {
                bodyPaint.color = muted
                canvas.drawText("Sin egresos en el período", colMid + 8f, ry, bodyPaint)
                ry += 14f
            } else {
                report.expenseByCategory.take(6).forEach { cat ->
                    bodyPaint.color = ink
                    canvas.drawText(cat.category.take(22), colMid + 8f, ry, bodyPaint)
                    monoPaint.color = expenseColor
                    canvas.drawText(
                        "${Formatters.formatMoney(cat.amountCents, sym)} (${Formatters.formatPercentage(cat.percentage)})",
                        pageWidth - margin,
                        ry,
                        monoPaint
                    )
                    ry += 14f
                }
            }

            bodyBoldPaint.color = ink
            bodyPaint.color = ink
            monoPaint.color = ink
            y = maxOf(ly, ry) + 22f
        }

        // Movements Table
        canvas.drawText("DETALLE DE MOVIMIENTOS (${report.entries.size})", margin, y, sectionPaint)
        y += 14f

        val colDate = margin
        val colConcept = margin + 62f
        val colCat = margin + 210f
        val colDept = margin + 305f
        val colAmountRight = margin + 432f
        val colBalRight = pageWidth - margin

        fun drawTableHeader(posY: Float): Float {
            fillPaint.color = emerald
            canvas.drawRect(margin, posY, pageWidth - margin, posY + 20f, fillPaint)
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("Fecha", colDate + 4f, posY + 13.5f, hPaint)
            canvas.drawText("Concepto", colConcept, posY + 13.5f, hPaint)
            canvas.drawText("Categoría", colCat, posY + 13.5f, hPaint)
            canvas.drawText("Depto.", colDept, posY + 13.5f, hPaint)
            hPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Importe", colAmountRight, posY + 13.5f, hPaint)
            canvas.drawText("Saldo acum.", colBalRight - 4f, posY + 13.5f, hPaint)
            return posY + 22f
        }

        y = drawTableHeader(y)
        val chronological = report.entries.asReversed()
        if (chronological.isEmpty()) {
            y += 16f
            bodyPaint.color = muted
            canvas.drawText("No hay movimientos registrados en este período.", margin + 6f, y, bodyPaint)
        } else {
            chronological.forEachIndexed { idx, item ->
                if (y > pageHeight - 62f) {
                    y = startNextPage()
                    y = drawTableHeader(y)
                }
                val tx = item.entity
                val isIncome = tx.type == TransactionType.INCOME.code
                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAF9F6")
                    canvas.drawRect(margin, y, pageWidth - margin, y + 18f, fillPaint)
                }
                bodyPaint.color = muted
                bodyPaint.textSize = 7.9f
                canvas.drawText(Formatters.formatShortDate(tx.dateMillis), colDate + 4f, y + 12.5f, bodyPaint)
                bodyPaint.color = ink
                canvas.drawText(tx.title.take(24), colConcept, y + 12.5f, bodyPaint)
                bodyPaint.color = muted
                canvas.drawText(tx.category.take(15), colCat, y + 12.5f, bodyPaint)
                bodyPaint.color = emerald
                canvas.drawText(tx.department.ifBlank { "General" }.take(13), colDept, y + 12.5f, bodyPaint)

                monoPaint.textSize = 8.0f
                monoPaint.color = if (isIncome) incomeColor else expenseColor
                val signed = if (isIncome) tx.amountCents else -tx.amountCents
                canvas.drawText(Formatters.formatMoney(signed, sym, showPlus = true), colAmountRight, y + 12.5f, monoPaint)

                monoPaint.color = ink
                canvas.drawText(Formatters.formatMoney(item.runningBalanceCents, sym), colBalRight - 4f, y + 12.5f, monoPaint)

                y += 18f
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", "Informe PDF — ${report.period.label}")
        file
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun csvEscape(value: String): String {
        val sanitized = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$sanitized\""
    }
}
