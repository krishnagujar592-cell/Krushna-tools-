package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.EditorFontFamily
import com.example.model.PdfEditorSnapshot
import com.example.model.PdfHighlightAnnotation
import com.example.model.PdfInkStroke
import com.example.model.PdfStampAnnotation
import com.example.model.PdfTextAnnotation
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * High-precision PDF Text & Markup Export Engine.
 * Renders source PDF pages (or creates fresh A4 pages) and burns vector text blocks,
 * whiteout/cover-and-replace patches, highlights, stamps, and freehand pen signatures
 * cleanly into a new PDF file.
 */
object PdfTextEditorEngine {

    private const val DEFAULT_A4_W = 595
    private const val DEFAULT_A4_H = 842

    /**
     * Creates a clean blank A4 PDF so customers can author a brand-new PDF in the text editor.
     */
    fun createBlankA4Pdf(context: Context, titlePrefix: String = "New_Document"): File {
        val doc = PdfDocument()
        val info = PdfDocument.PageInfo.Builder(DEFAULT_A4_W, DEFAULT_A4_H, 1).create()
        val page = doc.startPage(info)
        page.canvas.drawColor(Color.WHITE)
        doc.finishPage(page)

        val dest = File(PdfGraphicsHelpers.tempDir(context), PdfGraphicsHelpers.uniqueFileName(titlePrefix, "pdf"))
        return PdfGraphicsHelpers.writePdfDocument(doc, dest)
    }

    /**
     * Exports the source PDF combined with all text edits, whiteout patches, highlights,
     * vector stamps, ink signatures, and any appended blank pages.
     */
    fun exportEditedPdf(
        context: Context,
        sourceFile: File,
        snapshot: PdfEditorSnapshot,
        outputBaseName: String = "Edited_PDF"
    ): File {
        val outDoc = PdfDocument()
        var outPageNumber = 1

        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val srcPageCount = renderer.pageCount
                for (pageIdx in 0 until srcPageCount) {
                    renderer.openPage(pageIdx).use { srcPage ->
                        val pageW = srcPage.width.coerceAtLeast(300)
                        val pageH = srcPage.height.coerceAtLeast(300)

                        // Render crisp 2x bitmap of original page to preserve sharp typography & graphics
                        val renderScale = 2.0f
                        val bmpW = (pageW * renderScale).roundToInt().coerceAtMost(2400)
                        val bmpH = (pageH * renderScale).roundToInt().coerceAtMost(3200)
                        val pageBitmap = android.graphics.Bitmap.createBitmap(
                            bmpW,
                            bmpH,
                            android.graphics.Bitmap.Config.ARGB_8888
                        )
                        try {
                            val bmpCanvas = Canvas(pageBitmap)
                            bmpCanvas.drawColor(Color.WHITE)
                            srcPage.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, outPageNumber++).create()
                            val outPage = outDoc.startPage(pageInfo)
                            val canvas = outPage.canvas
                            canvas.drawColor(Color.WHITE)
                            canvas.drawBitmap(
                                pageBitmap,
                                Rect(0, 0, bmpW, bmpH),
                                RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG)
                            )

                            drawPageAnnotations(
                                canvas = canvas,
                                pageW = pageW.toFloat(),
                                pageH = pageH.toFloat(),
                                pageIndex = pageIdx,
                                snapshot = snapshot
                            )

                            outDoc.finishPage(outPage)
                        } finally {
                            pageBitmap.recycle()
                        }
                    }
                }

                // Append any extra blank pages added inside the editor
                for (extraIdx in 0 until snapshot.extraBlankPages) {
                    val pageIdx = srcPageCount + extraIdx
                    val pageInfo = PdfDocument.PageInfo.Builder(DEFAULT_A4_W, DEFAULT_A4_H, outPageNumber++).create()
                    val outPage = outDoc.startPage(pageInfo)
                    val canvas = outPage.canvas
                    canvas.drawColor(Color.WHITE)

                    drawPageAnnotations(
                        canvas = canvas,
                        pageW = DEFAULT_A4_W.toFloat(),
                        pageH = DEFAULT_A4_H.toFloat(),
                        pageIndex = pageIdx,
                        snapshot = snapshot
                    )

                    outDoc.finishPage(outPage)
                }
            }
        }

        val dest = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName(outputBaseName, "pdf")
        )
        return PdfGraphicsHelpers.writePdfDocument(outDoc, dest)
    }

    private fun drawPageAnnotations(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        pageIndex: Int,
        snapshot: PdfEditorSnapshot
    ) {
        // 1. Translucent Highlighter Strips (drawn underneath text so text stays crisp)
        snapshot.highlights
            .filter { it.pageIndex == pageIndex }
            .forEach { hl -> drawHighlight(canvas, pageW, pageH, hl) }

        // 2. Text Blocks & Whiteout Cover-and-Replace Patches
        snapshot.texts
            .filter { it.pageIndex == pageIndex }
            .forEach { txt -> drawTextAnnotation(canvas, pageW, pageH, txt) }

        // 3. Vector Stamps
        snapshot.stamps
            .filter { it.pageIndex == pageIndex }
            .forEach { stamp -> drawStampAnnotation(canvas, pageW, pageH, stamp) }

        // 4. Freehand Ink / Signature Strokes
        snapshot.strokes
            .filter { it.pageIndex == pageIndex }
            .forEach { stroke -> drawInkStroke(canvas, pageW, pageH, stroke) }
    }

    private fun drawHighlight(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        hl: PdfHighlightAnnotation
    ) {
        val left = (hl.xNorm * pageW).coerceIn(0f, pageW)
        val top = (hl.yNorm * pageH).coerceIn(0f, pageH)
        val right = (left + hl.widthNorm * pageW).coerceAtMost(pageW)
        val bottom = (top + hl.heightNorm * pageH).coerceAtMost(pageH)

        val baseColor = hl.colorHex.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                98,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(left, top, right, bottom), 4f, 4f, paint)
    }

    private fun drawTextAnnotation(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        item: PdfTextAnnotation
    ) {
        val left = (item.xNorm * pageW).coerceIn(6f, pageW - 40f)
        val top = (item.yNorm * pageH).coerceIn(6f, pageH - 24f)
        val maxBoxWidth = max(60, ((item.widthNorm * pageW).coerceAtMost(pageW - left - 8f)).roundToInt())

        val baseFamily = when (item.fontFamily) {
            EditorFontFamily.SANS -> Typeface.SANS_SERIF
            EditorFontFamily.SERIF -> Typeface.SERIF
            EditorFontFamily.MONO -> Typeface.MONOSPACE
        }
        val typefaceStyle = when {
            item.bold && item.italic -> Typeface.BOLD_ITALIC
            item.bold -> Typeface.BOLD
            item.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }

        // Scale font size relative to A4 baseline width (595pt)
        val scaleRatio = pageW / DEFAULT_A4_W.toFloat()
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.colorHex.toInt()
            textSize = (item.fontSizeSp * scaleRatio).coerceIn(7f, 96f)
            typeface = Typeface.create(baseFamily, typefaceStyle)
        }

        val displayText = item.text.ifBlank { " " }
        val layout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, textPaint, maxBoxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .build()

        // Optional opaque cover / whiteout background behind text (ideal for replacing PDF text!)
        item.backgroundColorHex?.let { bgHex ->
            val padH = 6f * scaleRatio
            val padV = 4f * scaleRatio
            val bgRect = RectF(
                (left - padH).coerceAtLeast(0f),
                (top - padV).coerceAtLeast(0f),
                (left + maxBoxWidth + padH).coerceAtMost(pageW),
                (top + layout.height + padV).coerceAtMost(pageH)
            )
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgHex.toInt()
                this.style = Paint.Style.FILL
            }
            canvas.drawRoundRect(bgRect, 3f * scaleRatio, 3f * scaleRatio, bgPaint)
        }

        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawStampAnnotation(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        stamp: PdfStampAnnotation
    ) {
        val scaleRatio = (pageW / DEFAULT_A4_W.toFloat()) * stamp.scale
        val cx = (stamp.xNorm * pageW).coerceIn(48f, pageW - 48f)
        val cy = (stamp.yNorm * pageH).coerceIn(28f, pageH - 28f)

        val accent = stamp.colorHex.toInt()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 16f * scaleRatio
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 9.5f * scaleRatio
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val textW = max(titlePaint.measureText(stamp.text), subPaint.measureText(stamp.subText))
        val boxW = textW + 28f * scaleRatio
        val boxH = if (stamp.subText.isNotBlank()) 44f * scaleRatio else 32f * scaleRatio

        val rect = RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, Color.red(accent), Color.green(accent), Color.blue(accent))
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scaleRatio
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(-8f)
        canvas.drawRoundRect(rect, 7f * scaleRatio, 7f * scaleRatio, fillPaint)
        canvas.drawRoundRect(rect, 7f * scaleRatio, 7f * scaleRatio, borderPaint)
        if (stamp.subText.isNotBlank()) {
            canvas.drawText(stamp.text, 0f, -1f * scaleRatio, titlePaint)
            canvas.drawText(stamp.subText, 0f, 13f * scaleRatio, subPaint)
        } else {
            canvas.drawText(stamp.text, 0f, 6f * scaleRatio, titlePaint)
        }
        canvas.restore()
    }

    private fun drawInkStroke(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        stroke: PdfInkStroke
    ) {
        if (stroke.points.isEmpty()) return
        val scaleRatio = pageW / DEFAULT_A4_W.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.colorHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = (stroke.strokeWidthPt * scaleRatio).coerceIn(1.2f, 24f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (stroke.points.size == 1) {
            val pt = stroke.points.first()
            canvas.drawCircle(pt.x * pageW, pt.y * pageH, paint.strokeWidth / 2f, paint)
            return
        }

        val path = Path()
        val first = stroke.points.first()
        path.moveTo(first.x * pageW, first.y * pageH)
        for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            val midX = ((prev.x + curr.x) / 2f) * pageW
            val midY = ((prev.y + curr.y) / 2f) * pageH
            path.quadTo(prev.x * pageW, prev.y * pageH, midX, midY)
        }
        val last = stroke.points.last()
        path.lineTo(last.x * pageW, last.y * pageH)
        canvas.drawPath(path, paint)
    }
}
