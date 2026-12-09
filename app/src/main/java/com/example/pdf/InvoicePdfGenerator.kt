package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.InvoiceWithDetails
import com.example.model.DocumentType
import com.example.model.FormatUtils
import com.example.model.ItemType
import com.example.model.PaymentMethod
import com.example.model.SignatureCodec
import com.example.model.WorkshopSettings
import java.io.File
import java.io.FileOutputStream

object InvoicePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 24f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2) // 547f
    private const val FOOTER_HEIGHT = 96f
    private const val FOOTER_BOTTOM_MARGIN = 16f

    private val COLOR_NAVY_DEEP = Color.parseColor("#031B2E")
    private val COLOR_NAVY = Color.parseColor("#062C49")
    private val COLOR_CYAN = Color.parseColor("#00A8E8")
    private val COLOR_CYAN_LIGHT = Color.parseColor("#38BDF8")
    private val COLOR_AMBER = Color.parseColor("#D97706")
    private val COLOR_TEAL = Color.parseColor("#0D9488")
    private val COLOR_RED = Color.parseColor("#DC2626")
    private val COLOR_BG_LIGHT = Color.parseColor("#F4F7FA")
    private val COLOR_ROW_ALT = Color.parseColor("#F8FAFC")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_MUTED = Color.parseColor("#475569")

    fun generateInvoicePdf(
        context: Context,
        details: InvoiceWithDetails,
        settings: WorkshopSettings
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeDocNum = details.invoice.documentNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(exportDir, "khubara_${safeDocNum}_${System.currentTimeMillis()}.pdf")

        val cairoTypeface = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        val cairoBold = Typeface.create(cairoTypeface, Typeface.BOLD)
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.workshop_logo)

        val document = PdfDocument()
        val contentMaxY = if (settings.showFooterInPdf) {
            PAGE_HEIGHT - FOOTER_HEIGHT - FOOTER_BOTTOM_MARGIN - 12f
        } else {
            PAGE_HEIGHT - 24f
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

        fun drawBaseDecorations(c: Canvas) {
            c.drawColor(Color.WHITE)
            if (settings.showWatermarkInPdf && logoBitmap != null) {
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 18 }
                val wmW = 340f
                val wmH = wmW * (logoBitmap.height.toFloat() / logoBitmap.width.toFloat())
                val left = (PAGE_WIDTH - wmW) / 2f
                val top = (PAGE_HEIGHT - wmH) / 2f
                c.drawBitmap(logoBitmap, null, RectF(left, top, left + wmW, top + wmH), wmPaint)
            }
        }

        fun finishCurrentPage(c: Canvas, pNum: Int) {
            if (settings.showFooterInPdf) {
                drawOfficialFooter(c, settings, logoBitmap, cairoTypeface, cairoBold)
            }
            drawPageNumber(c, pNum, cairoTypeface)
            document.finishPage(page)
        }

        fun startNextPage(): Float {
            finishCurrentPage(canvas, pageNum)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            drawBaseDecorations(canvas)
            return drawContinuationHeader(canvas, details, cairoTypeface, cairoBold)
        }

        drawBaseDecorations(canvas)
        var cursorY = drawFirstPageHeader(canvas, details, settings, logoBitmap, cairoTypeface, cairoBold)
        cursorY += 10f
        cursorY = drawCustomerAndVehicleCard(canvas, details, settings, cursorY, cairoTypeface, cairoBold)
        cursorY += 12f

        // Items Table
        val sortedItems = details.sortedItems
        if (sortedItems.isNotEmpty()) {
            if (cursorY + 46f > contentMaxY) {
                cursorY = startNextPage()
            }
            cursorY = drawItemsTableHeader(canvas, cursorY, cairoBold)

            sortedItems.forEachIndexed { index, item ->
                val itemLayout = buildRtlLayout(
                    text = item.name.ifBlank { "-" },
                    width = 230,
                    textSize = 9.5f,
                    color = COLOR_TEXT_DARK,
                    typeface = cairoTypeface
                )
                val rowHeight = (itemLayout.height + 12f).coerceAtLeast(24f)
                if (cursorY + rowHeight > contentMaxY) {
                    cursorY = startNextPage()
                    cursorY = drawItemsTableHeader(canvas, cursorY, cairoBold)
                }
                drawItemRow(
                    canvas = canvas,
                    y = cursorY,
                    rowHeight = rowHeight,
                    index = index + 1,
                    itemLayout = itemLayout,
                    typeLabel = ItemType.fromName(item.itemType).labelAr,
                    qtyText = FormatUtils.formatAmount(item.quantity),
                    unitPriceText = FormatUtils.formatAmount(item.unitPrice),
                    totalText = FormatUtils.formatAmount(item.lineTotal),
                    alternate = index % 2 == 1,
                    typeface = cairoTypeface,
                    bold = cairoBold
                )
                cursorY += rowHeight
            }
            cursorY += 12f
        }

        // Totals + Notes section
        val summaryHeight = estimateSummaryBoxHeight(details, settings)
        val notesText = details.invoice.notes.trim()
        val notesLayout = if (notesText.isNotEmpty()) {
            buildRtlLayout(notesText, 240, 9f, COLOR_TEXT_DARK, cairoTypeface)
        } else null
        val notesBlockHeight = if (notesLayout != null) notesLayout.height + 34f else 0f
        val combinedHeight = maxOf(summaryHeight, notesBlockHeight)

        if (cursorY + combinedHeight > contentMaxY) {
            cursorY = startNextPage()
        }

        drawFinancialSummaryBox(canvas, details, settings, cursorY, cairoTypeface, cairoBold)
        if (notesLayout != null) {
            drawNotesBox(canvas, notesLayout, cursorY, summaryHeight.coerceAtLeast(notesBlockHeight), cairoBold)
        }
        cursorY += combinedHeight + 12f

        // Payments section
        if (settings.showPaymentsInPdf && details.payments.isNotEmpty()) {
            val paymentsBlockHeight = 28f + (details.payments.size * 22f) + 10f
            if (cursorY + paymentsBlockHeight > contentMaxY) {
                cursorY = startNextPage()
            }
            cursorY = drawPaymentsTable(canvas, details, settings, cursorY, cairoTypeface, cairoBold)
            cursorY += 10f
        }

        // Signature section
        val strokes = SignatureCodec.decode(details.invoice.signaturePointsJson)
        if (settings.showSignatureInPdf && (strokes.isNotEmpty() || details.invoice.signerName.isNotBlank())) {
            val sigHeight = 82f
            if (cursorY + sigHeight > contentMaxY) {
                cursorY = startNextPage()
            }
            drawSignatureBox(canvas, details, strokes, cursorY, cairoTypeface, cairoBold)
        }

        finishCurrentPage(canvas, pageNum)

        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }

    private fun drawFirstPageHeader(
        canvas: Canvas,
        details: InvoiceWithDetails,
        settings: WorkshopSettings,
        logoBitmap: Bitmap?,
        typeface: Typeface,
        bold: Typeface
    ): Float {
        val top = 18f
        val height = 92f
        val rect = RectF(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, top + height)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY_DEEP }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)

        // Bottom cyan accent strip inside header
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CYAN }
        canvas.drawRect(MARGIN_H + 10f, top + height - 3f, PAGE_WIDTH - MARGIN_H - 10f, top + height, accentPaint)

        // Logo on left side
        if (logoBitmap != null) {
            val logoH = 74f
            val logoW = logoH * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            val logoRect = RectF(MARGIN_H + 10f, top + 9f, MARGIN_H + 10f + logoW, top + 9f + logoH)
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG))
        }

        // Document badge + metadata on right side
        val badgeColor = when (details.docType) {
            DocumentType.MAINTENANCE_INVOICE -> COLOR_CYAN
            DocumentType.TAX_INVOICE -> COLOR_TEAL
            DocumentType.QUOTE -> COLOR_AMBER
        }
        val badgeRect = RectF(PAGE_WIDTH - MARGIN_H - 150f, top + 12f, PAGE_WIDTH - MARGIN_H - 14f, top + 36f)
        canvas.drawRoundRect(badgeRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })

        drawTextCenteredInRect(canvas, details.docType.titleAr, badgeRect, 11f, Color.WHITE, bold)

        val rightX = PAGE_WIDTH - MARGIN_H - 14f
        val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("الرقم: ${details.invoice.documentNumber}", rightX, top + 54f, infoPaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
            this.typeface = typeface
            textAlign = Paint.Align.RIGHT
        }
        val dateText = FormatUtils.formatDateTime(details.invoice.timestampMillis, settings.showTimeInPdf)
        canvas.drawText("التاريخ: $dateText", rightX, top + 70f, subPaint)
        canvas.drawText(
            "العملة: ${details.currency.nameAr} (${details.currency.symbol})",
            rightX,
            top + 83f,
            subPaint
        )

        // Center brand label
        val centerBrandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        val centerX = PAGE_WIDTH / 2f - 15f
        canvas.drawText(settings.footerTitleAr, centerX, top + 38f, centerBrandPaint)
        val enPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CYAN_LIGHT
            textSize = 8.5f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(settings.footerTitleEn, centerX, top + 53f, enPaint)

        return top + height
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        details: InvoiceWithDetails,
        typeface: Typeface,
        bold: Typeface
    ): Float {
        val top = 18f
        val height = 34f
        val rect = RectF(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, top + height)
        canvas.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY_DEEP })

        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "${details.docType.titleAr} - ${details.invoice.documentNumber}",
            PAGE_WIDTH - MARGIN_H - 12f,
            top + 21f,
            rightPaint
        )

        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CYAN_LIGHT
            textSize = 9.5f
            this.typeface = typeface
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(
            "العميل: ${details.invoice.customerName.ifBlank { "-" }}",
            MARGIN_H + 12f,
            top + 21f,
            leftPaint
        )
        return top + height + 10f
    }

    private fun drawCustomerAndVehicleCard(
        canvas: Canvas,
        details: InvoiceWithDetails,
        settings: WorkshopSettings,
        startY: Float,
        typeface: Typeface,
        bold: Typeface
    ): Float {
        val showVehicle = settings.showVehicleDetailsInPdf
        val cardHeight = if (showVehicle) 74f else 42f
        val rect = RectF(MARGIN_H, startY, PAGE_WIDTH - MARGIN_H, startY + cardHeight)

        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_LIGHT })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_BORDER
            }
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 8.5f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_DARK
            textSize = 9.5f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }

        // Row 1: Customer Name & Phone
        val r1Y = startY + 15f
        val rightColX = PAGE_WIDTH - MARGIN_H - 12f
        val midColX = PAGE_WIDTH / 2f + 10f

        canvas.drawText("العميل:", rightColX, r1Y, labelPaint)
        canvas.drawText(details.invoice.customerName.ifBlank { "عميل نقدي" }, rightColX - 42f, r1Y, valuePaint)

        canvas.drawText("الجوال:", midColX, r1Y, labelPaint)
        canvas.drawText(details.invoice.customerPhone.ifBlank { "-" }, midColX - 40f, r1Y, valuePaint)

        if (showVehicle) {
            val dividerY = startY + 26f
            canvas.drawLine(
                MARGIN_H + 10f,
                dividerY,
                PAGE_WIDTH - MARGIN_H - 10f,
                dividerY,
                Paint().apply { color = COLOR_BORDER; strokeWidth = 0.7f }
            )

            val r2Y = startY + 42f
            canvas.drawText("المركبة:", rightColX, r2Y, labelPaint)
            canvas.drawText(details.invoice.vehicleModel.ifBlank { "-" }, rightColX - 42f, r2Y, valuePaint)

            canvas.drawText("رقم اللوحة:", midColX, r2Y, labelPaint)
            canvas.drawText(details.invoice.plateNumber.ifBlank { "-" }, midColX - 54f, r2Y, valuePaint)

            val r3Y = startY + 60f
            canvas.drawText("الشاسيه:", rightColX, r3Y, labelPaint)
            canvas.drawText(details.invoice.vinNumber.ifBlank { "-" }, rightColX - 46f, r3Y, valuePaint)

            canvas.drawText("العداد:", midColX, r3Y, labelPaint)
            val odo = details.invoice.odometer.ifBlank { "-" }
            canvas.drawText(if (odo == "-") "-" else "$odo كم", midColX - 40f, r3Y, valuePaint)
        }

        return startY + cardHeight
    }

    private fun drawItemsTableHeader(canvas: Canvas, y: Float, bold: Typeface): Float {
        val h = 24f
        val rect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + h)
        canvas.drawRoundRect(rect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY })

        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        val textY = y + 15.5f
        canvas.drawText("#", 554f, textY, p)
        canvas.drawText("البند / الخدمة / قطعة الغيار", 418f, textY, p)
        canvas.drawText("النوع", 268f, textY, p)
        canvas.drawText("الكمية", 206f, textY, p)
        canvas.drawText("السعر", 142f, textY, p)
        canvas.drawText("الإجمالي", 64f, textY, p)

        return y + h
    }

    private fun drawItemRow(
        canvas: Canvas,
        y: Float,
        rowHeight: Float,
        index: Int,
        itemLayout: StaticLayout,
        typeLabel: String,
        qtyText: String,
        unitPriceText: String,
        totalText: String,
        alternate: Boolean,
        typeface: Typeface,
        bold: Typeface
    ) {
        val rect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + rowHeight)
        if (alternate) {
            canvas.drawRect(rect, Paint().apply { color = COLOR_ROW_ALT })
        }
        canvas.drawLine(
            MARGIN_H,
            y + rowHeight,
            PAGE_WIDTH - MARGIN_H,
            y + rowHeight,
            Paint().apply { color = COLOR_BORDER; strokeWidth = 0.6f }
        )

        val centerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_DARK
            textSize = 9f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val boldCenterP = TextPaint(centerP).apply { this.typeface = bold }
        val midY = y + (rowHeight / 2f) + 3.5f

        canvas.drawText(index.toString(), 554f, midY, centerP)

        // Draw RTL wrapped item description at x = 304..534
        canvas.save()
        val textTop = y + ((rowHeight - itemLayout.height) / 2f)
        canvas.translate(304f, textTop)
        itemLayout.draw(canvas)
        canvas.restore()

        canvas.drawText(typeLabel, 268f, midY, centerP.apply { color = COLOR_TEXT_MUTED })
        canvas.drawText(qtyText, 206f, midY, centerP.apply { color = COLOR_TEXT_DARK })
        canvas.drawText(unitPriceText, 142f, midY, centerP)
        canvas.drawText(totalText, 64f, midY, boldCenterP)
    }

    private fun estimateSummaryBoxHeight(details: InvoiceWithDetails, settings: WorkshopSettings): Float {
        var rows = 2 // Items total + Labor
        if (settings.showDiscountInPdf && details.invoice.discountAmount > 0.0) rows++
        if (settings.showTaxInPdf && (details.invoice.taxRatePercent > 0.0 || details.docType == DocumentType.TAX_INVOICE)) rows++
        rows++ // Grand total
        if (details.docType != DocumentType.QUOTE || details.totalPaid > 0.0) {
            rows += 2 // Paid & Remaining
        }
        return (rows * 20f) + 22f
    }

    private fun drawFinancialSummaryBox(
        canvas: Canvas,
        details: InvoiceWithDetails,
        settings: WorkshopSettings,
        startY: Float,
        typeface: Typeface,
        bold: Typeface
    ) {
        val boxLeft = MARGIN_H
        val boxRight = 286f
        val boxHeight = estimateSummaryBoxHeight(details, settings)
        val rect = RectF(boxLeft, startY, boxRight, startY + boxHeight)

        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_LIGHT })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_BORDER
            }
        )

        val currency = details.currency
        var y = startY + 18f

        fun drawRow(label: String, value: String, valueColor: Int = COLOR_TEXT_DARK, isBold: Boolean = false) {
            val lp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 9f
                this.typeface = if (isBold) bold else typeface
                textAlign = Paint.Align.RIGHT
            }
            val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = valueColor
                textSize = 9.5f
                this.typeface = bold
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText(label, boxRight - 10f, y, lp)
            canvas.drawText(value, boxLeft + 10f, y, vp)
            y += 19f
        }

        drawRow("مجموع القطع والخدمات:", FormatUtils.formatMoney(details.itemsTotal, currency))
        drawRow("أجور اليد / المصنعية:", FormatUtils.formatMoney(details.invoice.laborCost, currency))

        if (settings.showDiscountInPdf && details.invoice.discountAmount > 0.0) {
            drawRow("الخصم:", "- ${FormatUtils.formatMoney(details.invoice.discountAmount, currency)}", COLOR_AMBER)
        }
        if (settings.showTaxInPdf && (details.invoice.taxRatePercent > 0.0 || details.docType == DocumentType.TAX_INVOICE)) {
            drawRow(
                "الضريبة (${FormatUtils.formatAmount(details.invoice.taxRatePercent)}%):",
                FormatUtils.formatMoney(details.taxAmount, currency)
            )
        }

        // Grand Total Highlight Pill
        val totalBar = RectF(boxLeft + 6f, y - 12f, boxRight - 6f, y + 10f)
        canvas.drawRoundRect(totalBar, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY_DEEP })
        val totalLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        val totalValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CYAN_LIGHT
            textSize = 10.5f
            this.typeface = bold
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("الإجمالي النهائي:", boxRight - 12f, y + 3f, totalLabelPaint)
        canvas.drawText(FormatUtils.formatMoney(details.grandTotal, currency), boxLeft + 12f, y + 3f, totalValuePaint)
        y += 25f

        if (details.docType != DocumentType.QUOTE || details.totalPaid > 0.0) {
            drawRow("المبلغ المدفوع:", FormatUtils.formatMoney(details.totalPaid, currency), COLOR_TEAL)
            val remColor = if (details.remainingBalance > 0.0) COLOR_RED else COLOR_TEAL
            drawRow("المتبقي:", FormatUtils.formatMoney(details.remainingBalance, currency), remColor, isBold = true)
        }
    }

    private fun drawNotesBox(
        canvas: Canvas,
        notesLayout: StaticLayout,
        startY: Float,
        boxHeight: Float,
        bold: Typeface
    ) {
        val left = 298f
        val right = PAGE_WIDTH - MARGIN_H
        val rect = RectF(left, startY, right, startY + boxHeight)

        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_BORDER
            }
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_NAVY
            textSize = 9.5f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("ملاحظات وشروط الضمان:", right - 10f, startY + 17f, titlePaint)

        canvas.save()
        canvas.translate(left + 10f, startY + 24f)
        notesLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawPaymentsTable(
        canvas: Canvas,
        details: InvoiceWithDetails,
        settings: WorkshopSettings,
        startY: Float,
        typeface: Typeface,
        bold: Typeface
    ): Float {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_NAVY
            textSize = 10f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("تفاصيل الدفعات المستلمة:", PAGE_WIDTH - MARGIN_H, startY + 12f, titlePaint)

        var y = startY + 18f
        val headerRect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 20f)
        canvas.drawRoundRect(headerRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY_DEEP })

        val hp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("التاريخ", 490f, y + 13f, hp)
        canvas.drawText("طريقة الدفع", 360f, y + 13f, hp)
        canvas.drawText("البيان", 210f, y + 13f, hp)
        canvas.drawText("المبلغ", 75f, y + 13f, hp)
        y += 20f

        details.payments.forEachIndexed { idx, payment ->
            val rowH = 20f
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + rowH, Paint().apply { color = COLOR_ROW_ALT })
            }
            val rp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_DARK
                textSize = 8.5f
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                FormatUtils.formatDateTime(payment.paymentDateMillis, settings.showTimeInPdf),
                490f,
                y + 13.5f,
                rp
            )
            canvas.drawText(PaymentMethod.fromName(payment.method).labelAr, 360f, y + 13.5f, rp)
            canvas.drawText(payment.note.ifBlank { "-" }, 210f, y + 13.5f, rp)
            canvas.drawText(
                FormatUtils.formatMoney(payment.amount, details.currency),
                75f,
                y + 13.5f,
                rp.apply { this.typeface = bold; color = COLOR_TEAL }
            )
            y += rowH
        }
        return y
    }

    private fun drawSignatureBox(
        canvas: Canvas,
        details: InvoiceWithDetails,
        strokes: List<List<com.example.model.SignaturePoint>>,
        startY: Float,
        typeface: Typeface,
        bold: Typeface
    ) {
        val boxLeft = MARGIN_H
        val boxRight = 260f
        val boxHeight = 76f
        val rect = RectF(boxLeft, startY, boxRight, startY + boxHeight)

        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_BORDER
            }
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_NAVY
            textSize = 8.5f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        val signer = details.invoice.signerName.trim()
        val label = if (signer.isNotEmpty()) "التوقيع الإلكتروني ($signer):" else "التوقيع الإلكتروني:"
        canvas.drawText(label, boxRight - 10f, startY + 14f, titlePaint)

        if (strokes.isNotEmpty()) {
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_NAVY_DEEP
                style = Paint.Style.STROKE
                strokeWidth = 2f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val padLeft = boxLeft + 14f
            val padTop = startY + 20f
            val padWidth = (boxRight - boxLeft) - 28f
            val padHeight = boxHeight - 28f

            strokes.forEach { pts ->
                if (pts.isNotEmpty()) {
                    val path = Path()
                    val first = pts.first()
                    path.moveTo(padLeft + first.x * padWidth, padTop + first.y * padHeight)
                    for (i in 1 until pts.size) {
                        val pt = pts[i]
                        path.lineTo(padLeft + pt.x * padWidth, padTop + pt.y * padHeight)
                    }
                    canvas.drawPath(path, sigPaint)
                }
            }
        } else {
            val emptySigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("معتمد إلكترونياً", (boxLeft + boxRight) / 2f, startY + 46f, emptySigPaint)
        }
    }

    private fun drawOfficialFooter(
        canvas: Canvas,
        settings: WorkshopSettings,
        logoBitmap: Bitmap?,
        typeface: Typeface,
        bold: Typeface
    ) {
        val top = PAGE_HEIGHT - FOOTER_HEIGHT - FOOTER_BOTTOM_MARGIN
        val rect = RectF(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, top + FOOTER_HEIGHT)

        // Dark Navy Card matching brand identity
        canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY_DEEP })

        // Top glowing cyan border line
        canvas.drawRect(
            MARGIN_H + 14f,
            top,
            PAGE_WIDTH - MARGIN_H - 14f,
            top + 2.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CYAN }
        )

        // Vertical divider between left brand block & right contact block
        val dividerX = 296f
        canvas.drawLine(
            dividerX,
            top + 14f,
            dividerX,
            top + FOOTER_HEIGHT - 14f,
            Paint().apply { color = Color.parseColor("#1E3A5F"); strokeWidth = 1f }
        )

        // LEFT SIDE: Clear workshop logo + Arabic & English names + Description
        if (logoBitmap != null) {
            val logoH = 52f
            val logoW = logoH * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            val logoRect = RectF(MARGIN_H + 8f, top + 10f, MARGIN_H + 8f + logoW, top + 10f + logoH)
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG))

            val brandX = MARGIN_H + 12f + logoW + 4f
            val availableBrandWidth = (dividerX - 8f) - brandX
            if (availableBrandWidth > 60f) {
                val titleArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 9.5f
                    this.typeface = bold
                    textAlign = Paint.Align.LEFT
                }
                val titleEnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CYAN_LIGHT
                    textSize = 7.5f
                    this.typeface = bold
                    textAlign = Paint.Align.LEFT
                }
                canvas.drawText(settings.footerTitleAr, brandX, top + 28f, titleArPaint)
                canvas.drawText(settings.footerTitleEn, brandX, top + 41f, titleEnPaint)
            }
        }

        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 7.8f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(settings.footerDescription, (MARGIN_H + dividerX) / 2f, top + 79f, descPaint)

        // RIGHT SIDE: Address, Primary Phone, Extra Phones, Email with crisp vector icons
        val iconCenterX = PAGE_WIDTH - MARGIN_H - 16f
        val textRightX = iconCenterX - 14f
        val iconCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D3B5E") }
        val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CYAN_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CYAN_LIGHT }

        val normalContactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 8.2f
            this.typeface = typeface
            textAlign = Paint.Align.RIGHT
        }
        val primaryPhonePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            this.typeface = bold
            textAlign = Paint.Align.RIGHT
        }

        // 1. Address
        val y1 = top + 20f
        canvas.drawCircle(iconCenterX, y1 - 3f, 6.5f, iconCirclePaint)
        canvas.drawCircle(iconCenterX, y1 - 4f, 2.2f, iconFillPaint)
        canvas.drawText(settings.footerAddress, textRightX, y1, normalContactPaint)

        // 2. Primary Phone
        val y2 = top + 40f
        canvas.drawCircle(iconCenterX, y2 - 3f, 6.5f, iconCirclePaint)
        canvas.drawLine(iconCenterX - 2.5f, y2 - 5.5f, iconCenterX + 2.5f, y2 - 0.5f, iconStrokePaint)
        canvas.drawText(settings.footerPrimaryPhone, textRightX, y2, primaryPhonePaint)

        // 3. Extra Phones
        val y3 = top + 60f
        canvas.drawCircle(iconCenterX, y3 - 3f, 6.5f, iconCirclePaint)
        canvas.drawRect(iconCenterX - 2.5f, y3 - 6f, iconCenterX + 2.5f, y3, iconStrokePaint)
        canvas.drawText(settings.footerExtraPhones, textRightX, y3, normalContactPaint)

        // 4. Email
        val y4 = top + 80f
        canvas.drawCircle(iconCenterX, y4 - 3f, 6.5f, iconCirclePaint)
        canvas.drawRect(iconCenterX - 3.5f, y4 - 5.5f, iconCenterX + 3.5f, y4 - 0.5f, iconStrokePaint)
        canvas.drawText(settings.footerEmail, textRightX, y4, normalContactPaint)
    }

    private fun drawPageNumber(canvas: Canvas, pageNum: Int, typeface: Typeface) {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 8f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("صفحة $pageNum", PAGE_WIDTH / 2f, PAGE_HEIGHT - 5f, p)
    }

    private fun buildRtlLayout(
        text: String,
        width: Int,
        textSize: Float,
        color: Int,
        typeface: Typeface
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
            .build()
    }

    private fun drawTextCenteredInRect(
        canvas: Canvas,
        text: String,
        rect: RectF,
        textSize: Float,
        color: Int,
        typeface: Typeface
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val y = rect.centerY() - bounds.exactCenterY()
        canvas.drawText(text, rect.centerX(), y, paint)
    }
}
