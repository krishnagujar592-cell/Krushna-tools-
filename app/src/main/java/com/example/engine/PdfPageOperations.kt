package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.model.ToolActionSpec
import com.example.model.ToolExecutionResult
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object PdfPageOperations {

    fun executeOrganize(
        context: Context,
        op: ToolActionSpec.OrganizeOp,
        inputFiles: List<File>,
        param1: String
    ): ToolExecutionResult {
        val primary = inputFiles.first()
        val origBytes = inputFiles.sumOf { it.length() }

        if (op.mode == "SPLIT_EVERY") {
            val zipFile = File(
                PdfGraphicsHelpers.outputDir(context),
                PdfGraphicsHelpers.uniqueFileName("split_pages", "zip")
            )
            var count = 0
            ParcelFileDescriptor.open(primary, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    count = renderer.pageCount
                    ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                        for (i in 0 until count) {
                            val singleDoc = PdfDocument()
                            renderIntoPdf(renderer, i, singleDoc, 1)
                            val tmp = File(PdfGraphicsHelpers.tempDir(context), "page_${i + 1}.pdf")
                            PdfGraphicsHelpers.writePdfDocument(singleDoc, tmp)
                            zos.putNextEntry(ZipEntry("page_${i + 1}.pdf"))
                            zos.write(tmp.readBytes())
                            zos.closeEntry()
                            tmp.delete()
                        }
                    }
                }
            }
            return ToolExecutionResult(
                outputFile = zipFile,
                mimeType = "application/zip",
                pageCount = count,
                originalSizeBytes = origBytes,
                outputSizeBytes = zipFile.length(),
                summary = "Split $count pages into individual PDFs inside a ZIP archive."
            )
        }

        val outDoc = PdfDocument()
        var outPageNum = 0

        if (op.mode == "MERGE") {
            for (file in inputFiles) {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        for (i in 0 until r.pageCount) {
                            outPageNum++
                            renderIntoPdf(r, i, outDoc, outPageNum)
                        }
                    }
                }
            }
        } else if (op.mode == "INTERLEAVE" && inputFiles.size >= 2) {
            ParcelFileDescriptor.open(inputFiles[0], ParcelFileDescriptor.MODE_READ_ONLY).use { pfd1 ->
                ParcelFileDescriptor.open(inputFiles[1], ParcelFileDescriptor.MODE_READ_ONLY).use { pfd2 ->
                    PdfRenderer(pfd1).use { r1 ->
                        PdfRenderer(pfd2).use { r2 ->
                            val maxP = max(r1.pageCount, r2.pageCount)
                            for (i in 0 until maxP) {
                                if (i < r1.pageCount) { outPageNum++; renderIntoPdf(r1, i, outDoc, outPageNum) }
                                if (i < r2.pageCount) { outPageNum++; renderIntoPdf(r2, i, outDoc, outPageNum) }
                            }
                        }
                    }
                }
            }
        } else {
            ParcelFileDescriptor.open(primary, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { r ->
                    val total = r.pageCount
                    val indices: List<Int?> = when (op.mode) {
                        "SPLIT_RANGE" -> parsePageSelection(param1, total)
                        "ODD" -> (0 until total).filter { it % 2 == 0 }
                        "EVEN" -> (0 until total).filter { it % 2 == 1 }.ifEmpty { listOf(0) }
                        "REVERSE" -> (total - 1 downTo 0).toList()
                        "REMOVE_FIRST" -> if (total > 1) (1 until total).toList() else listOf(0)
                        "REMOVE_LAST" -> if (total > 1) (0 until total - 1).toList() else listOf(0)
                        "DUPLICATE_ALL" -> (0 until total).flatMap { listOf(it, it) }
                        "DELETE_PAGES" -> {
                            val toDrop = parsePageSelection(param1, total).toSet()
                            (0 until total).filterNot { it in toDrop }.ifEmpty { listOf(0) }
                        }
                        "REORDER" -> parsePageSelection(param1, total).ifEmpty { (0 until total).toList() }
                        "BLANK_START" -> listOf<Int?>(null) + (0 until total).toList()
                        "BLANK_END" -> (0 until total).toList() + listOf<Int?>(null)
                        "BLANK_BETWEEN" -> (0 until total).flatMap { listOf<Int?>(it, null) }
                        "EXTRACT_SINGLE" -> {
                            val p = (param1.trim().toIntOrNull() ?: 1).coerceIn(1, total) - 1
                            listOf(p)
                        }
                        "FIRST_HALF" -> (0 until max(1, total / 2)).toList()
                        "SECOND_HALF" -> (max(0, total / 2) until total).toList().ifEmpty { listOf(0) }
                        "REPEAT_DOC" -> {
                            val reps = (param1.trim().toIntOrNull() ?: 2).coerceIn(1, 5)
                            (1..reps).flatMap { (0 until total).toList() }
                        }
                        "BOOKLET" -> {
                            val seq = mutableListOf<Int>()
                            var lo = 0
                            var hi = total - 1
                            while (lo <= hi) {
                                seq.add(hi)
                                if (lo != hi) seq.add(lo)
                                lo++
                                hi--
                            }
                            seq
                        }
                        else -> (0 until total).toList()
                    }
                    for (idx in indices) {
                        outPageNum++
                        if (idx == null) {
                            val blank = outDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, outPageNum).create())
                            blank.canvas.drawColor(Color.WHITE)
                            outDoc.finishPage(blank)
                        } else {
                            renderIntoPdf(r, idx, outDoc, outPageNum)
                        }
                    }
                }
            }
        }

        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outPageNum,
            originalSizeBytes = origBytes,
            outputSizeBytes = outFile.length(),
            summary = "Completed ${op.mode.replace('_', ' ').lowercase()} — generated $outPageNum page(s)."
        )
    }

    fun executeGeometry(
        context: Context,
        op: ToolActionSpec.GeometryOp,
        inputFile: File
    ): ToolExecutionResult {
        val outDoc = PdfDocument()
        var outCount = 0

        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                val total = r.pageCount
                when (op.mode) {
                    "NUP_2", "NUP_4" -> {
                        val perSheet = if (op.mode == "NUP_2") 2 else 4
                        val sheetW = if (op.mode == "NUP_2") 842 else 595
                        val sheetH = if (op.mode == "NUP_2") 595 else 842
                        val cols = 2
                        val rows = if (perSheet == 2) 1 else 2
                        val cellW = (sheetW - 48f) / cols
                        val cellH = (sheetH - 48f) / rows
                        var i = 0
                        while (i < total) {
                            outCount++
                            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(sheetW, sheetH, outCount).create())
                            page.canvas.drawColor(Color.WHITE)
                            for (slot in 0 until perSheet) {
                                if (i + slot >= total) break
                                val bmp = renderRendererPage(r, i + slot, 1.5f)
                                val cIdx = slot % cols
                                val rIdx = slot / cols
                                val rect = RectF(
                                    18f + cIdx * (cellW + 12f),
                                    18f + rIdx * (cellH + 12f),
                                    18f + cIdx * (cellW + 12f) + cellW,
                                    18f + rIdx * (cellH + 12f) + cellH
                                )
                                PdfGraphicsHelpers.drawFitBitmap(page.canvas, bmp, rect)
                                bmp.recycle()
                            }
                            outDoc.finishPage(page)
                            i += perSheet
                        }
                    }
                    "POSTER_2X2" -> {
                        for (i in 0 until total) {
                            val bmp = renderRendererPage(r, i, 2.0f)
                            val hw = bmp.width / 2
                            val hh = bmp.height / 2
                            for (ry in 0..1) {
                                for (rx in 0..1) {
                                    outCount++
                                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, outCount).create())
                                    page.canvas.drawColor(Color.WHITE)
                                    val srcRect = Rect(rx * hw, ry * hh, (rx + 1) * hw, (ry + 1) * hh)
                                    page.canvas.drawBitmap(bmp, srcRect, RectF(18f, 18f, 577f, 824f), Paint(Paint.FILTER_BITMAP_FLAG))
                                    outDoc.finishPage(page)
                                }
                            }
                            bmp.recycle()
                        }
                    }
                    else -> {
                        for (i in 0 until total) {
                            val bmp = renderRendererPage(r, i, 1.6f)
                            val transformed = transformBitmapForGeometry(bmp, op, i)
                            val outW = when (op.mode) {
                                "CENTER_A4" -> 595
                                "CENTER_LETTER" -> 612
                                "ADD_MARGIN" -> (transformed.width / 1.6f + op.value * 2).toInt()
                                else -> max(100, (transformed.width / 1.6f).toInt())
                            }
                            val outH = when (op.mode) {
                                "CENTER_A4" -> 842
                                "CENTER_LETTER" -> 792
                                "ADD_MARGIN" -> (transformed.height / 1.6f + op.value * 2).toInt()
                                else -> max(100, (transformed.height / 1.6f).toInt())
                            }
                            outCount++
                            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(outW, outH, outCount).create())
                            page.canvas.drawColor(Color.WHITE)
                            val target = when (op.mode) {
                                "ADD_MARGIN" -> RectF(op.value, op.value, outW - op.value, outH - op.value)
                                "SCALE_CONTENT" -> {
                                    val s = op.value.coerceIn(0.4f, 1.4f)
                                    val nw = outW * s
                                    val nh = outH * s
                                    val l = (outW - nw) / 2f
                                    val t = (outH - nh) / 2f
                                    RectF(l, t, l + nw, t + nh)
                                }
                                else -> RectF(0f, 0f, outW.toFloat(), outH.toFloat())
                            }
                            PdfGraphicsHelpers.drawFitBitmap(page.canvas, transformed, target)
                            outDoc.finishPage(page)
                            if (transformed != bmp) transformed.recycle()
                            bmp.recycle()
                        }
                    }
                }
            }
        }

        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outCount,
            originalSizeBytes = inputFile.length(),
            outputSizeBytes = outFile.length(),
            summary = "Geometry transform applied across $outCount page(s)."
        )
    }

    fun executeCompress(
        context: Context,
        op: ToolActionSpec.CompressOp,
        inputFile: File
    ): ToolExecutionResult {
        val outDoc = PdfDocument()
        var outCount = 0
        val scale = (op.dpi / 72f).coerceIn(0.75f, 2.5f)

        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                for (i in 0 until r.pageCount) {
                    val raw = renderRendererPage(r, i, scale)
                    val trimmed = if (op.mode == "TRIM_EDGE") {
                        val dx = (raw.width * 0.06f).toInt()
                        val dy = (raw.height * 0.06f).toInt()
                        Bitmap.createBitmap(raw, dx, dy, max(1, raw.width - dx * 2), max(1, raw.height - dy * 2))
                    } else raw

                    val filtered = if (op.mode != "STANDARD" && op.mode != "CAP_A4" && op.mode != "TRIM_EDGE") {
                        PdfGraphicsHelpers.applyColorFilter(trimmed, op.mode)
                    } else trimmed

                    val baos = ByteArrayOutputStream()
                    filtered.compress(Bitmap.CompressFormat.JPEG, op.jpegQuality.coerceIn(30, 95), baos)
                    val jpegBytes = baos.toByteArray()
                    val recompressed = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)

                    val pageW = if (op.mode == "CAP_A4") 595 else max(100, (raw.width / scale).toInt())
                    val pageH = if (op.mode == "CAP_A4") 842 else max(100, (raw.height / scale).toInt())

                    outCount++
                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, outCount).create())
                    page.canvas.drawColor(Color.WHITE)
                    PdfGraphicsHelpers.drawFitBitmap(page.canvas, recompressed, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()))
                    outDoc.finishPage(page)

                    recompressed.recycle()
                    if (filtered != trimmed) filtered.recycle()
                    if (trimmed != raw) trimmed.recycle()
                    raw.recycle()
                }
            }
        }

        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName("opt_${op.dpi}dpi", "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        val delta = ((1.0 - outFile.length().toDouble() / max(1L, inputFile.length())) * 100.0)
        val pctMsg = if (delta > 0) "Saved %.0f%% space".format(delta) else "Optimized at ${op.dpi} DPI"
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outCount,
            originalSizeBytes = inputFile.length(),
            outputSizeBytes = outFile.length(),
            summary = "$pctMsg (${PdfGraphicsHelpers.formatBytes(outFile.length())}) across $outCount page(s)."
        )
    }

    fun executeStamp(
        context: Context,
        op: ToolActionSpec.StampOp,
        inputFile: File,
        userText: String
    ): ToolExecutionResult {
        val text = userText.ifBlank { op.defaultText }.ifBlank { "PDF KRUSHNA" }
        val outDoc = PdfDocument()
        var outCount = 0
        val timestamp = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US).format(Date())

        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                val total = r.pageCount
                for (i in 0 until total) {
                    val bmp = renderRendererPage(r, i, 1.6f)
                    val baseW = max(200, (bmp.width / 1.6f).toInt())
                    val baseH = max(200, (bmp.height / 1.6f).toInt())
                    val pageW = if (op.mode == "NOTE_MARGIN") baseW + 170 else baseW
                    outCount++
                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(pageW, baseH, outCount).create())
                    val c = page.canvas
                    c.drawColor(Color.WHITE)
                    PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(0f, 0f, baseW.toFloat(), baseH.toFloat()))
                    drawStampOverlay(c, op.mode, text, timestamp, i + 1, total, baseW, baseH, pageW)
                    outDoc.finishPage(page)
                    bmp.recycle()
                }
            }
        }

        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName("stamp_${op.mode.lowercase()}", "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outCount,
            originalSizeBytes = inputFile.length(),
            outputSizeBytes = outFile.length(),
            summary = "Applied stamp/annotation across $outCount page(s)."
        )
    }

    fun executeColorFilter(
        context: Context,
        op: ToolActionSpec.ColorFilterOp,
        inputFile: File
    ): ToolExecutionResult {
        val outDoc = PdfDocument()
        var outCount = 0
        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                for (i in 0 until r.pageCount) {
                    val bmp = renderRendererPage(r, i, 1.5f)
                    val styled = PdfGraphicsHelpers.applyColorFilter(bmp, op.filterId)
                    val w = max(120, (bmp.width / 1.5f).toInt())
                    val h = max(120, (bmp.height / 1.5f).toInt())
                    outCount++
                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(w, h, outCount).create())
                    PdfGraphicsHelpers.drawFitBitmap(page.canvas, styled, RectF(0f, 0f, w.toFloat(), h.toFloat()))
                    outDoc.finishPage(page)
                    styled.recycle()
                    bmp.recycle()
                }
            }
        }
        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName("filter_${op.filterId.lowercase()}", "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outCount,
            originalSizeBytes = inputFile.length(),
            outputSizeBytes = outFile.length(),
            summary = "Applied ${op.filterId.replace('_', ' ').lowercase()} style to $outCount page(s)."
        )
    }

    fun executePageSize(
        context: Context,
        op: ToolActionSpec.PageSizeOp,
        inputFile: File
    ): ToolExecutionResult {
        val outDoc = PdfDocument()
        var outCount = 0
        ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                for (i in 0 until r.pageCount) {
                    val bmp = renderRendererPage(r, i, 1.6f)
                    outCount++
                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(op.widthPt, op.heightPt, outCount).create())
                    val c = page.canvas
                    c.drawColor(Color.WHITE)
                    when (op.mode) {
                        "PUNCH_HOLE" -> {
                            PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(54f, 16f, op.widthPt - 16f, op.heightPt - 16f))
                            val holeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1.5f }
                            listOf(op.heightPt * 0.2f, op.heightPt * 0.5f, op.heightPt * 0.8f).forEach { cy ->
                                c.drawCircle(24f, cy, 9f, holeP)
                            }
                        }
                        "SPIRAL_BIND" -> {
                            PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(48f, 14f, op.widthPt - 14f, op.heightPt - 14f))
                            val coilP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8"); style = Paint.Style.STROKE; strokeWidth = 1.2f }
                            var cy = 36f
                            while (cy < op.heightPt - 28f) {
                                c.drawRect(14f, cy, 26f, cy + 10f, coilP)
                                cy += 28f
                            }
                        }
                        "CROP_MARKS", "REG_GUIDES" -> {
                            val pad = 28f
                            PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(pad, pad, op.widthPt - pad, op.heightPt - pad))
                            val markP = Paint().apply { color = Color.BLACK; strokeWidth = 0.9f }
                            val len = 18f
                            // Four corners
                            c.drawLine(pad - len, pad, pad - 4f, pad, markP)
                            c.drawLine(pad, pad - len, pad, pad - 4f, markP)
                            c.drawLine(op.widthPt - pad + 4f, pad, op.widthPt - pad + len, pad, markP)
                            c.drawLine(op.widthPt - pad, pad - len, op.widthPt - pad, pad - 4f, markP)
                            c.drawLine(pad - len, op.heightPt - pad, pad - 4f, op.heightPt - pad, markP)
                            c.drawLine(pad, op.heightPt - pad + 4f, pad, op.heightPt - pad + len, markP)
                            c.drawLine(op.widthPt - pad + 4f, op.heightPt - pad, op.widthPt - pad + len, op.heightPt - pad, markP)
                            c.drawLine(op.widthPt - pad, op.heightPt - pad + 4f, op.widthPt - pad, op.heightPt - pad + len, markP)
                            if (op.mode == "REG_GUIDES") {
                                val cx = op.widthPt / 2f
                                val cy = op.heightPt / 2f
                                c.drawCircle(cx, 14f, 6f, Paint().apply { style = Paint.Style.STROKE; color = Color.BLACK; strokeWidth = 0.8f })
                                c.drawCircle(cx, op.heightPt - 14f, 6f, Paint().apply { style = Paint.Style.STROKE; color = Color.BLACK; strokeWidth = 0.8f })
                                c.drawCircle(14f, cy, 6f, Paint().apply { style = Paint.Style.STROKE; color = Color.BLACK; strokeWidth = 0.8f })
                                c.drawCircle(op.widthPt - 14f, cy, 6f, Paint().apply { style = Paint.Style.STROKE; color = Color.BLACK; strokeWidth = 0.8f })
                            }
                        }
                        else -> PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(10f, 10f, op.widthPt - 10f, op.heightPt - 10f))
                    }
                    outDoc.finishPage(page)
                    bmp.recycle()
                }
            }
        }
        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName("size_${op.widthPt}x${op.heightPt}", "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(outDoc, outFile)
        return ToolExecutionResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            pageCount = outCount,
            originalSizeBytes = inputFile.length(),
            outputSizeBytes = outFile.length(),
            summary = "Formatted $outCount page(s) to ${op.widthPt}×${op.heightPt} pt."
        )
    }

    private fun drawStampOverlay(
        c: Canvas,
        mode: String,
        text: String,
        timestamp: String,
        pageNum: Int,
        total: Int,
        w: Int,
        h: Int,
        pageW: Int
    ) {
        when (mode) {
            "WATERMARK_DIAG" -> {
                c.save()
                c.rotate(-38f, w / 2f, h / 2f)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(62, 201, 49, 43)
                    textSize = min(w, h) * 0.085f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                }
                c.drawText(text.take(26), w / 2f, h / 2f, p)
                c.restore()
            }
            "WATERMARK_TILE" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(42, 14, 107, 116)
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                }
                for (row in 0..4) {
                    for (col in 0..2) {
                        c.save()
                        val x = 50f + col * (w / 3f)
                        val y = 90f + row * (h / 5f)
                        c.rotate(-28f, x, y)
                        c.drawText(text.take(18), x, y, p)
                        c.restore()
                    }
                }
            }
            "RUBBER_RED", "RUBBER_GREEN", "RUBBER_BLUE" -> {
                val color = when (mode) {
                    "RUBBER_GREEN" -> Color.parseColor("#059669")
                    "RUBBER_BLUE" -> Color.parseColor("#2563EB")
                    else -> Color.parseColor("#C9312B")
                }
                c.save()
                c.rotate(-14f, w - 130f, 92f)
                val rect = RectF(w - 220f, 52f, w - 36f, 104f)
                c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color; style = Paint.Style.STROKE; strokeWidth = 3.5f
                })
                c.drawText(
                    text.take(14),
                    rect.centerX(),
                    rect.centerY() + 7f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = color; textSize = 18f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                    }
                )
                c.restore()
            }
            "TOP_BANNER" -> {
                c.drawRect(0f, 0f, w.toFloat(), 34f, Paint().apply { color = Color.parseColor("#C9312B") })
                c.drawText(
                    text.take(48),
                    w / 2f,
                    22f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 12f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
                )
            }
            "PAGE_NUM_BC" -> {
                c.drawText(
                    "$pageNum",
                    w / 2f,
                    h - 18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 12f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
                )
            }
            "PAGE_NUM_TR" -> {
                c.drawText(
                    "#$pageNum",
                    w - 28f,
                    26f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 12f; textAlign = Paint.Align.RIGHT; typeface = Typeface.DEFAULT_BOLD }
                )
            }
            "PAGE_X_OF_Y" -> {
                c.drawText(
                    "Page $pageNum of $total",
                    w / 2f,
                    h - 18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 11f; textAlign = Paint.Align.CENTER }
                )
            }
            "CUSTOM_HEADER" -> {
                c.drawText(
                    text.take(64),
                    w / 2f,
                    22f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E6B74"); textSize = 11f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
                )
            }
            "CUSTOM_FOOTER" -> {
                c.drawText(
                    text.take(64),
                    w / 2f,
                    h - 16f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 10.5f; textAlign = Paint.Align.CENTER }
                )
            }
            "TIMESTAMP" -> {
                c.drawText(
                    "Stamped: $timestamp",
                    w - 24f,
                    h - 16f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 9.5f; textAlign = Paint.Align.RIGHT; typeface = Typeface.MONOSPACE }
                )
            }
            "BATES" -> {
                val bates = "%s-%04d".format(text.uppercase().take(8), pageNum)
                c.drawText(
                    bates,
                    w - 24f,
                    h - 16f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C9312B"); textSize = 11f; textAlign = Paint.Align.RIGHT; typeface = Typeface.MONOSPACE }
                )
            }
            "BORDER_SOLID" -> {
                c.drawRect(14f, 14f, w - 14f, h - 14f, Paint().apply { color = Color.parseColor("#17161B"); style = Paint.Style.STROKE; strokeWidth = 2.5f })
            }
            "BORDER_DOUBLE" -> {
                c.drawRect(12f, 12f, w - 12f, h - 12f, Paint().apply { color = Color.parseColor("#C9312B"); style = Paint.Style.STROKE; strokeWidth = 3f })
                c.drawRect(20f, 20f, w - 20f, h - 20f, Paint().apply { color = Color.parseColor("#D9822B"); style = Paint.Style.STROKE; strokeWidth = 1.2f })
            }
            "NOTE_MARGIN" -> {
                c.drawLine(w.toFloat(), 0f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.parseColor("#C9312B"); strokeWidth = 1.5f })
                c.drawText("NOTES", w + 14f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E6B74"); textSize = 11f; typeface = Typeface.DEFAULT_BOLD })
                val rule = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.9f }
                var y = 62f
                while (y < h - 30f) {
                    c.drawLine(w + 12f, y, pageW - 14f, y, rule)
                    y += 24f
                }
            }
            "REDACT_TOP" -> {
                c.drawRect(24f, 18f, w - 24f, 92f, Paint().apply { color = Color.BLACK })
                c.drawText("REDACTED", w / 2f, 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 14f; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE })
            }
            "HIGHLIGHT_BANNER" -> {
                c.drawRect(24f, 108f, w - 24f, 142f, Paint().apply { color = Color.argb(95, 250, 204, 21) })
                c.drawText(text.take(40), 36f, 130f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#854D0E"); textSize = 11f; typeface = Typeface.DEFAULT_BOLD })
            }
        }
    }

    private fun transformBitmapForGeometry(bmp: Bitmap, op: ToolActionSpec.GeometryOp, pageIndex: Int): Bitmap {
        val m = Matrix()
        when (op.mode) {
            "ROTATE_ALL" -> m.postRotate(op.value)
            "ROTATE_ODD" -> if (pageIndex % 2 == 0) m.postRotate(op.value) else return bmp
            "ROTATE_EVEN" -> if (pageIndex % 2 == 1) m.postRotate(op.value) else return bmp
            "FORCE_PORTRAIT" -> if (bmp.width > bmp.height) m.postRotate(90f) else return bmp
            "FORCE_LANDSCAPE" -> if (bmp.height > bmp.width) m.postRotate(90f) else return bmp
            "FLIP_H" -> m.postScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
            "FLIP_V" -> m.postScale(1f, -1f, bmp.width / 2f, bmp.height / 2f)
            "CROP_PERCENT" -> {
                val p = op.value.coerceIn(0.05f, 0.3f)
                val dx = (bmp.width * p).toInt()
                val dy = (bmp.height * p).toInt()
                return Bitmap.createBitmap(bmp, dx, dy, max(1, bmp.width - dx * 2), max(1, bmp.height - dy * 2))
            }
            "CROP_TOP_BOTTOM" -> {
                val dy = (bmp.height * op.value.coerceIn(0.05f, 0.25f)).toInt()
                return Bitmap.createBitmap(bmp, 0, dy, bmp.width, max(1, bmp.height - dy * 2))
            }
            else -> return bmp
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    fun renderRendererPage(renderer: PdfRenderer, index: Int, scale: Float): Bitmap {
        renderer.openPage(index).use { p ->
            val w = max(1, (p.width * scale).toInt().coerceAtMost(2200))
            val h = max(1, (p.height * scale).toInt().coerceAtMost(3000))
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawColor(Color.WHITE)
            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bmp
        }
    }

    private fun renderIntoPdf(renderer: PdfRenderer, pageIndex: Int, outDoc: PdfDocument, outNumber: Int) {
        renderer.openPage(pageIndex).use { src ->
            val w = src.width
            val h = src.height
            val scale = 1.6f
            val bmp = Bitmap.createBitmap(max(1, (w * scale).toInt()), max(1, (h * scale).toInt()), Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawColor(Color.WHITE)
            src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(w, h, outNumber).create())
            PdfGraphicsHelpers.drawFitBitmap(page.canvas, bmp, RectF(0f, 0f, w.toFloat(), h.toFloat()))
            outDoc.finishPage(page)
            bmp.recycle()
        }
    }

    private fun parsePageSelection(spec: String, total: Int): List<Int> {
        val out = mutableListOf<Int>()
        spec.split(",").forEach { token ->
            val t = token.trim()
            if (t.contains("-")) {
                val parts = t.split("-")
                val a = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 1).coerceIn(1, total)
                val b = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: total).coerceIn(1, total)
                val range = if (a <= b) a..b else a downTo b
                range.forEach { out.add(it - 1) }
            } else {
                t.toIntOrNull()?.let { n ->
                    if (n in 1..total) out.add(n - 1)
                }
            }
        }
        return out.ifEmpty { (0 until total).toList() }
    }
}
