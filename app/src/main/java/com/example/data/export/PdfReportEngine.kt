package com.example.data.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withSave
import com.example.R
import com.example.core.security.CryptoManager
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportEngine {

    fun generateTableReportPdf(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        fileNamePrefix: String
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "${fileNamePrefix}_$stamp.pdf")

        val pdf = PdfDocument()
        val pageW = 595 // A4 width pt
        val pageH = 842 // A4 height pt
        val margin = 32f
        val contentW = pageW - margin * 2

        val headerBgPaint = Paint().apply { color = Color.parseColor("#14452F") }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#F4F8F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D4E0D8")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7F0E1")
            textSize = 9.5f
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#15241C")
            textSize = 9f
        }

        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = contentW / colCount

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.ic_krushidhan_emblem)
        val whiteBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        fun drawBanner(c: Canvas) {
            c.drawRect(0f, 0f, pageW.toFloat(), 68f, headerBgPaint)
            c.drawText("KRUSHIDHAN • KRUSHIDHAN PRODUCER COMPANY LIMITED", margin, 26f, subPaint)
            c.drawText(title, margin, 48f, titlePaint)
            val dateStr = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date())
            c.drawText("$subtitle  |  Generated: $dateStr", margin, 62f, subPaint)
            if (logoBitmap != null) {
                val badgeRect = RectF(pageW - margin - 48f, 10f, pageW - margin, 58f)
                c.drawRoundRect(badgeRect, 10f, 10f, whiteBadgePaint)
                val imgRect = RectF(badgeRect.left + 4f, badgeRect.top + 4f, badgeRect.right - 4f, badgeRect.bottom - 4f)
                c.drawBitmap(logoBitmap, null, imgRect, null)
            }
        }

        fun drawTableHeader(c: Canvas, yPos: Float): Float {
            c.drawRect(margin, yPos, pageW - margin, yPos + 24f, headerBgPaint)
            headers.forEachIndexed { idx, h ->
                drawClippedText(c, h, tableHeaderPaint, margin + idx * colWidth + 4f, yPos + 5f, colWidth - 8f)
            }
            return yPos + 24f
        }

        drawBanner(canvas)
        var y = drawTableHeader(canvas, 82f)

        rows.forEachIndexed { idx, row ->
            if (y > pageH - 50f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                drawBanner(canvas)
                y = drawTableHeader(canvas, 82f)
            }
            val rowH = 22f
            if (idx % 2 == 1) {
                canvas.drawRect(margin, y, pageW - margin, y + rowH, rowAltPaint)
            }
            canvas.drawRect(margin, y, pageW - margin, y + rowH, borderPaint)
            for (cIdx in 0 until colCount) {
                val valStr = row.getOrElse(cIdx) { "" }
                drawClippedText(canvas, valStr, cellPaint, margin + cIdx * colWidth + 4f, y + 5f, colWidth - 8f)
            }
            y += rowH
        }

        pdf.finishPage(page)
        outFile.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun generateFarmerIdCardAndProfilePdf(
        context: Context,
        farmer: FarmerEntity,
        includeSensitiveUnmasked: Boolean = false,
        plots: List<FarmerPlotEntity> = emptyList()
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val safeCode = farmer.farmerCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(dir, "Krushidhan_Farmer_${safeCode}.pdf")

        val pdf = PdfDocument()
        val pageW = 595
        val pageH = 842
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas

        val greenPaint = Paint().apply { color = Color.parseColor("#14452F") }
        val leafPaint = Paint().apply { color = Color.parseColor("#237A4B") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F5F8F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#14452F")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val whiteBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSmall = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7F0E1")
            textSize = 9.5f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F6659")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#15241C")
            textSize = 11.5f
        }

        // --- Printable ID Card Box (Top Half) ---
        val cardRect = RectF(40f, 36f, 555f, 300f)
        c.drawRoundRect(cardRect, 14f, 14f, cardBgPaint)
        c.drawRoundRect(cardRect, 14f, 14f, borderPaint)
        c.drawRect(40f, 36f, 555f, 92f, greenPaint)
        c.drawText("KRUSHIDHAN  •  PRODUCER COMPANY LIMITED", 56f, 60f, whiteBold)
        c.drawText("OFFICIAL FARMER IDENTITY CARD  |  GUJARAT", 56f, 78f, whiteSmall)
        val idLogoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.ic_krushidhan_emblem)
        if (idLogoBitmap != null) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val badgeRect = RectF(500f, 43f, 542f, 85f)
            c.drawRoundRect(badgeRect, 8f, 8f, badgePaint)
            val logoRect = RectF(badgeRect.left + 3f, badgeRect.top + 3f, badgeRect.right - 3f, badgeRect.bottom - 3f)
            c.drawBitmap(idLogoBitmap, null, logoRect, null)
        }

        // Farmer photo (if encrypted file exists)
        val photoBox = RectF(56f, 110f, 146f, 215f)
        c.drawRect(photoBox, borderPaint)
        val photoBytes = CryptoManager.decryptFileBytes(context, farmer.photoDocId)
        if (photoBytes != null) {
            val bmp = BitmapFactory.decodeByteArray(photoBytes, 0, photoBytes.size)
            if (bmp != null) {
                c.drawBitmap(bmp, null, photoBox, null)
            }
        } else {
            c.drawText("PHOTO", 82f, 166f, labelPaint)
        }

        // Core identity on ID card
        drawClippedText(c, "Farmer ID: ${farmer.farmerCode}", labelPaint, 164f, 112f, 240f)
        drawClippedText(c, farmer.fullName, TextPaint(valuePaint).apply {
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }, 164f, 130f, 250f)
        drawClippedText(c, "Mobile: ${farmer.mobile}", valuePaint, 164f, 156f, 240f)
        drawClippedText(c, "Village: ${farmer.village}", valuePaint, 164f, 176f, 240f)
        drawClippedText(c, "Taluka: ${farmer.taluka}, Dist: ${farmer.district}", valuePaint, 164f, 196f, 240f)
        drawClippedText(c, "Reg. Date: ${farmer.registrationDate}", labelPaint, 164f, 222f, 240f)

        // QR code on ID Card
        val qrPayload = "KRUSHIDHAN|${farmer.farmerCode}|${farmer.fullName}|${farmer.village}|${farmer.taluka}|${farmer.district}|${farmer.mobile}"
        QrGenerator.generateQrBitmap(qrPayload, 220)?.let { qr ->
            c.drawBitmap(qr, null, RectF(425f, 110f, 535f, 220f), null)
        }
        c.drawText("Scan QR to Verify", 440f, 236f, labelPaint)

        c.drawRect(40f, 274f, 555f, 300f, leafPaint)
        c.drawText("Authorized Farmer Member  •  ${farmer.farmerCode}", 56f, 291f, whiteSmall)

        // --- Detailed Profile Section (Bottom Half) ---
        var y = 330f
        c.drawText("COMPLETE FARMER PROFILE RECORD", 40f, y, labelPaint)
        y += 22f

        val accDisplay = if (includeSensitiveUnmasked) {
            CryptoManager.decryptText(farmer.bankAccountEncrypted).ifBlank { farmer.bankAccountMasked }
        } else farmer.bankAccountMasked
        val aadhaarDisplay = if (includeSensitiveUnmasked) {
            CryptoManager.decryptText(farmer.aadhaarEncrypted).ifBlank { farmer.aadhaarMasked }
        } else farmer.aadhaarMasked
        val panDisplay = if (includeSensitiveUnmasked) {
            CryptoManager.decryptText(farmer.panEncrypted).ifBlank { farmer.panMasked }
        } else farmer.panMasked

        val details = listOf(
            "Father's Name" to farmer.fatherName.ifBlank { "-" },
            "Surname" to farmer.surname.ifBlank { "-" },
            "Gender / DOB" to "${farmer.gender.ifBlank { "-" }} / ${farmer.dob.ifBlank { "-" }}",
            "WhatsApp / Alt" to "${farmer.whatsappNumber.ifBlank { farmer.mobile }} / ${farmer.alternateMobile.ifBlank { "-" }}",
            "Address" to "${farmer.address.ifBlank { "-" }} (PIN: ${farmer.pinCode.ifBlank { "-" }})",
            "Account Holder" to farmer.accountHolderName.ifBlank { "-" },
            "Bank & Branch" to "${farmer.bankName.ifBlank { "-" }} — ${farmer.branchName.ifBlank { "-" }}",
            "IFSC Code" to farmer.ifscCode.ifBlank { "-" },
            "Bank Account" to accDisplay.ifBlank { "-" },
            "Aadhaar Number" to aadhaarDisplay.ifBlank { "-" },
            "PAN Number" to panDisplay.ifBlank { "-" },
            "Notes" to farmer.notes.ifBlank { "-" }
        )

        details.forEach { (k, v) ->
            drawClippedText(c, "$k:", labelPaint, 40f, y, 140f)
            drawClippedText(c, v, valuePaint, 185f, y, 370f)
            y += 24f
        }

        if (plots.isNotEmpty() && y < pageH - 60f) {
            y += 6f
            c.drawText("REGISTERED LAND PLOTS & CROPS (${plots.size})", 40f, y, labelPaint)
            y += 18f
            plots.take(6).forEach { plot ->
                if (y <= pageH - 30f) {
                    val areaStr = if (plot.areaValue > 0.0) " • ${plot.areaValue} ${plot.areaUnit}" else ""
                    val coords = String.format(Locale.US, "%.5f, %.5f", plot.latitude, plot.longitude)
                    drawClippedText(c, "${plot.plotName}:", labelPaint, 40f, y, 140f)
                    drawClippedText(c, "${plot.cropName} (${plot.season})$areaStr  |  GPS: $coords", valuePaint, 185f, y, 370f)
                    y += 20f
                }
            }
        }

        pdf.finishPage(page)
        outFile.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    pdfFile.inputStream().use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun drawClippedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Float
    ) {
        val layout = StaticLayout.Builder.obtain(
            text.ifBlank { "-" },
            0,
            text.ifBlank { "-" }.length,
            paint,
            maxWidth.toInt().coerceAtLeast(20)
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(1)
            .build()
        canvas.withSave {
            translate(x, y)
            layout.draw(this)
        }
    }
}
