package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import com.example.model.PdfTool
import com.example.model.ToolActionSpec
import com.example.model.ToolExecutionResult
import com.example.model.WorkspaceFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object PdfToolEngine {

    fun listWorkspaceFiles(context: Context): List<WorkspaceFile> {
        val dir = PdfGraphicsHelpers.outputDir(context)
        return dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val mime = mimeForExtension(file.extension)
                val pages = if (file.extension.equals("pdf", ignoreCase = true)) {
                    PdfGraphicsHelpers.getPdfPageCount(file)
                } else 0
                WorkspaceFile(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    mimeType = mime,
                    sizeBytes = file.length(),
                    lastModified = file.lastModified(),
                    pageCount = pages
                )
            }.orEmpty()
    }

    fun deleteWorkspaceFile(file: File): Boolean = file.exists() && file.delete()

    fun mimeForExtension(ext: String): String = when (ext.lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "zip" -> "application/zip"
        "html" -> "text/html"
        else -> "text/plain"
    }

    fun executeTool(
        context: Context,
        tool: PdfTool,
        pdfFiles: List<File>,
        imageUris: List<Uri>,
        param1: String,
        param2: String
    ): ToolExecutionResult {
        return when (val action = tool.action) {
            is ToolActionSpec.OrganizeOp -> PdfPageOperations.executeOrganize(context, action, pdfFiles, param1)
            is ToolActionSpec.GeometryOp -> PdfPageOperations.executeGeometry(context, action, pdfFiles.first())
            is ToolActionSpec.CompressOp -> PdfPageOperations.executeCompress(context, action, pdfFiles.first())
            is ToolActionSpec.StampOp -> PdfPageOperations.executeStamp(context, action, pdfFiles.first(), param1)
            is ToolActionSpec.ColorFilterOp -> PdfPageOperations.executeColorFilter(context, action, pdfFiles.first())
            is ToolActionSpec.PageSizeOp -> PdfPageOperations.executePageSize(context, action, pdfFiles.first())
            is ToolActionSpec.ConvertToPdfOp -> executeConvertToPdf(context, action, imageUris, param1, param2)
            is ToolActionSpec.ExportFromPdfOp -> executeExportFromPdf(context, action, pdfFiles.first())
            is ToolActionSpec.TemplateOp -> {
                val (file, pages) = PdfTemplateGenerator.generateFromTextOrTemplate(context, action.templateId, param1, param2)
                ToolExecutionResult(
                    outputFile = file,
                    mimeType = "application/pdf",
                    pageCount = pages,
                    originalSizeBytes = 0L,
                    outputSizeBytes = file.length(),
                    summary = "Generated print-ready ${tool.name} (${PdfGraphicsHelpers.formatBytes(file.length())})."
                )
            }
            is ToolActionSpec.UtilityOp -> executeUtility(context, action, pdfFiles, param1, param2)
        }
    }

    private fun executeConvertToPdf(
        context: Context,
        op: ToolActionSpec.ConvertToPdfOp,
        imageUris: List<Uri>,
        param1: String,
        param2: String
    ): ToolExecutionResult {
        if (op.mode.startsWith("IMAGES_")) {
            val bitmaps = if (imageUris.isNotEmpty()) {
                imageUris.mapNotNull { uri ->
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
            } else {
                listOf(createDemoArtworkBitmap())
            }
            val doc = PdfDocument()
            var pageCount = 0
            when (op.mode) {
                "IMAGES_GRID" -> {
                    val cols = 2
                    val rows = 3
                    val perPage = cols * rows
                    var idx = 0
                    while (idx < bitmaps.size) {
                        pageCount++
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageCount).create())
                        page.canvas.drawColor(Color.WHITE)
                        val cw = (595f - 60f) / cols
                        val ch = (842f - 76f) / rows
                        for (s in 0 until perPage) {
                            val bmp = bitmaps.getOrNull(idx + s) ?: break
                            val c = s % cols
                            val r = s / cols
                            val rect = RectF(24f + c * (cw + 12f), 28f + r * (ch + 12f), 24f + c * (cw + 12f) + cw, 28f + r * (ch + 12f) + ch)
                            PdfGraphicsHelpers.drawFitBitmap(page.canvas, bmp, rect)
                        }
                        doc.finishPage(page)
                        idx += perPage
                    }
                }
                "IMAGES_FULLBLEED" -> {
                    bitmaps.forEach { bmp ->
                        pageCount++
                        val maxSide = 842f
                        val ratio = min(maxSide / bmp.width, maxSide / bmp.height)
                        val pw = max(120, (bmp.width * ratio).toInt())
                        val ph = max(120, (bmp.height * ratio).toInt())
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageCount).create())
                        PdfGraphicsHelpers.drawFitBitmap(page.canvas, bmp, RectF(0f, 0f, pw.toFloat(), ph.toFloat()))
                        doc.finishPage(page)
                    }
                }
                else -> {
                    bitmaps.forEach { bmp ->
                        pageCount++
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageCount).create())
                        page.canvas.drawColor(Color.WHITE)
                        PdfGraphicsHelpers.drawFitBitmap(page.canvas, bmp, RectF(28f, 28f, 567f, 814f))
                        doc.finishPage(page)
                    }
                }
            }
            bitmaps.forEach { it.recycle() }
            val outFile = File(PdfGraphicsHelpers.outputDir(context), PdfGraphicsHelpers.uniqueFileName("photos_to_pdf", "pdf"))
            PdfGraphicsHelpers.writePdfDocument(doc, outFile)
            return ToolExecutionResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                pageCount = pageCount,
                originalSizeBytes = 0L,
                outputSizeBytes = outFile.length(),
                summary = "Converted ${max(1, imageUris.size)} image(s) into a $pageCount-page PDF."
            )
        }

        val (file, pages) = PdfTemplateGenerator.generateFromTextOrTemplate(context, op.mode, param1, param2)
        return ToolExecutionResult(
            outputFile = file,
            mimeType = "application/pdf",
            pageCount = pages,
            originalSizeBytes = 0L,
            outputSizeBytes = file.length(),
            summary = "Created $pages-page PDF (${PdfGraphicsHelpers.formatBytes(file.length())})."
        )
    }

    @Suppress("DEPRECATION")
    private fun executeExportFromPdf(
        context: Context,
        op: ToolActionSpec.ExportFromPdfOp,
        inputFile: File
    ): ToolExecutionResult {
        val dir = PdfGraphicsHelpers.outputDir(context)
        val orig = inputFile.length()

        return when (op.mode) {
            "PNG_ZIP", "JPG_ZIP", "WEBP_ZIP", "GRAY_PNG_ZIP", "DARK_PNG_ZIP" -> {
                val zipFile = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "zip"))
                var count = 0
                ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        count = r.pageCount
                        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                            for (i in 0 until count) {
                                val raw = PdfPageOperations.renderRendererPage(r, i, 1.8f)
                                val bmp = when (op.mode) {
                                    "GRAY_PNG_ZIP" -> PdfGraphicsHelpers.applyColorFilter(raw, "GRAYSCALE")
                                    "DARK_PNG_ZIP" -> PdfGraphicsHelpers.applyColorFilter(raw, "DARK_INVERT")
                                    else -> raw
                                }
                                val (fmt, ext, q) = when (op.mode) {
                                    "JPG_ZIP" -> Triple(Bitmap.CompressFormat.JPEG, "jpg", 92)
                                    "WEBP_ZIP" -> Triple(Bitmap.CompressFormat.WEBP, "webp", 86)
                                    else -> Triple(Bitmap.CompressFormat.PNG, "png", 100)
                                }
                                val baos = ByteArrayOutputStream()
                                bmp.compress(fmt, q, baos)
                                zos.putNextEntry(ZipEntry("page_${i + 1}.$ext"))
                                zos.write(baos.toByteArray())
                                zos.closeEntry()
                                if (bmp != raw) bmp.recycle()
                                raw.recycle()
                            }
                        }
                    }
                }
                ToolExecutionResult(zipFile, "application/zip", count, orig, zipFile.length(), "Exported $count page image(s) into ZIP pack.")
            }
            "FIRST_PNG", "LAST_PNG", "PRINT_300_PNG", "WEB_THUMB_PNG" -> {
                val pages = PdfGraphicsHelpers.getPdfPageCount(inputFile)
                val idx = if (op.mode == "LAST_PNG") max(0, pages - 1) else 0
                val scale = when (op.mode) {
                    "PRINT_300_PNG" -> 3.0f
                    "WEB_THUMB_PNG" -> 1.0f
                    else -> 2.0f
                }
                val bmp = PdfGraphicsHelpers.renderSinglePage(inputFile, idx, scale)
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "png"))
                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val dims = "${bmp.width}×${bmp.height}px"
                bmp.recycle()
                ToolExecutionResult(out, "image/png", 1, orig, out.length(), "Exported crisp PNG ($dims).")
            }
            "LONG_VERTICAL", "LONG_HORIZONTAL" -> {
                val bmps = mutableListOf<Bitmap>()
                ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        for (i in 0 until min(r.pageCount, 8)) {
                            bmps.add(PdfPageOperations.renderRendererPage(r, i, 1.2f))
                        }
                    }
                }
                val outBmp = if (op.mode == "LONG_VERTICAL") {
                    val w = bmps.maxOf { it.width }
                    val h = bmps.sumOf { it.height + 16 }
                    Bitmap.createBitmap(w, max(1, h), Bitmap.Config.ARGB_8888).also { combined ->
                        val c = Canvas(combined)
                        c.drawColor(Color.parseColor("#ECE8E1"))
                        var y = 8f
                        bmps.forEach { b ->
                            c.drawBitmap(b, (w - b.width) / 2f, y, null)
                            y += b.height + 16f
                        }
                    }
                } else {
                    val w = bmps.sumOf { it.width + 16 }
                    val h = bmps.maxOf { it.height }
                    Bitmap.createBitmap(max(1, w), h, Bitmap.Config.ARGB_8888).also { combined ->
                        val c = Canvas(combined)
                        c.drawColor(Color.parseColor("#ECE8E1"))
                        var x = 8f
                        bmps.forEach { b ->
                            c.drawBitmap(b, x, (h - b.height) / 2f, null)
                            x += b.width + 16f
                        }
                    }
                }
                val count = bmps.size
                bmps.forEach { it.recycle() }
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "png"))
                FileOutputStream(out).use { outBmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                outBmp.recycle()
                ToolExecutionResult(out, "image/png", count, orig, out.length(), "Stitched $count pages into one seamless PNG.")
            }
            "CONTACT_PNG", "SOCIAL_CARD", "SQUARE_PNG" -> {
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "png"))
                val canvasBmp = when (op.mode) {
                    "SQUARE_PNG" -> {
                        val b = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
                        val c = Canvas(b)
                        c.drawColor(Color.parseColor("#FBF8F3"))
                        val p1 = PdfGraphicsHelpers.renderSinglePage(inputFile, 0, 1.8f)
                        PdfGraphicsHelpers.drawFitBitmap(c, p1, RectF(70f, 70f, 1010f, 1010f))
                        p1.recycle()
                        b
                    }
                    "SOCIAL_CARD" -> {
                        val b = Bitmap.createBitmap(1200, 675, Bitmap.Config.ARGB_8888)
                        val c = Canvas(b)
                        c.drawColor(Color.parseColor("#17161B"))
                        c.drawRect(0f, 0f, 1200f, 12f, Paint().apply { color = Color.parseColor("#C9312B") })
                        val p1 = PdfGraphicsHelpers.renderSinglePage(inputFile, 0, 1.5f)
                        PdfGraphicsHelpers.drawFitBitmap(c, p1, RectF(680f, 56f, 1140f, 620f))
                        p1.recycle()
                        c.drawText("PDF KRUSHNA STUDIO", 64f, 180f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4FD1DC"); textSize = 24f; typeface = Typeface.DEFAULT_BOLD })
                        c.drawText(inputFile.nameWithoutExtension.take(22), 64f, 250f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 44f; typeface = Typeface.DEFAULT_BOLD })
                        c.drawText("${PdfGraphicsHelpers.getPdfPageCount(inputFile)} Pages • ${PdfGraphicsHelpers.formatBytes(orig)}", 64f, 320f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.LTGRAY; textSize = 26f })
                        b
                    }
                    else -> {
                        val count = min(PdfGraphicsHelpers.getPdfPageCount(inputFile), 9)
                        val cols = if (count <= 2) count else 3
                        val rows = max(1, ceil(count / cols.toDouble()).toInt())
                        val b = Bitmap.createBitmap(1080, rows * 440 + 60, Bitmap.Config.ARGB_8888)
                        val c = Canvas(b)
                        c.drawColor(Color.parseColor("#F5F1E9"))
                        val cw = (1080f - 80f) / cols
                        for (i in 0 until count) {
                            val p = PdfGraphicsHelpers.renderSinglePage(inputFile, i, 1.0f)
                            val col = i % cols
                            val row = i / cols
                            PdfGraphicsHelpers.drawFitBitmap(c, p, RectF(32f + col * (cw + 8f), 32f + row * 432f, 32f + col * (cw + 8f) + cw, 32f + row * 432f + 412f))
                            p.recycle()
                        }
                        b
                    }
                }
                FileOutputStream(out).use { canvasBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                canvasBmp.recycle()
                ToolExecutionResult(out, "image/png", 1, orig, out.length(), "Generated shareable PNG graphic.")
            }
            "HTML_EXPORT" -> {
                val sb = StringBuilder("<!doctype html><html><head><meta charset='utf-8'><title>PDF Krushna Export</title><style>body{background:#f5f2eb;font-family:sans-serif;text-align:center;padding:24px}img{max-width:92%;box-shadow:0 8px 24px rgba(0,0,0,.12);margin:16px auto;display:block;border-radius:8px}</style></head><body><h2>${inputFile.name}</h2>")
                val count = min(PdfGraphicsHelpers.getPdfPageCount(inputFile), 6)
                for (i in 0 until count) {
                    val bmp = PdfGraphicsHelpers.renderSinglePage(inputFile, i, 1.1f)
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    sb.append("<img src='data:image/jpeg;base64,$b64' alt='Page ${i + 1}'/>")
                    bmp.recycle()
                }
                sb.append("</body></html>")
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName("web_preview", "html"))
                out.writeText(sb.toString())
                ToolExecutionResult(out, "text/html", count, orig, out.length(), "Packaged $count page(s) into a self-contained HTML viewer.")
            }
            "SUMMARY_CARD" -> {
                val dims = PdfGraphicsHelpers.getPdfPageDimensions(inputFile)
                val sha = PdfGraphicsHelpers.computeDigest(inputFile, "SHA-256").take(24)
                val body = "File: ${inputFile.name}\nTotal Pages: ${dims.size}\nFile Size: ${PdfGraphicsHelpers.formatBytes(orig)}\nFirst Page: ${dims.firstOrNull()?.first ?: 0} × ${dims.firstOrNull()?.second ?: 0} pt\nSHA-256 Prefix: $sha…"
                val (file, pages) = PdfTemplateGenerator.generateFromTextOrTemplate(context, "RECEIPT", "PDF Summary Certificate", body)
                ToolExecutionResult(file, "application/pdf", pages, orig, file.length(), "Created visual PDF summary certificate.", reportText = body)
            }
            "BASE64_TXT" -> {
                val b64 = Base64.encodeToString(inputFile.readBytes(), Base64.NO_WRAP)
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName("pdf_base64", "txt"))
                out.writeText("data:application/pdf;base64,$b64")
                ToolExecutionResult(out, "text/plain", 0, orig, out.length(), "Encoded PDF into Base64 Data URI (${b64.length} chars).", reportText = "data:application/pdf;base64,${b64.take(260)}…")
            }
            "EXTRACT_STRINGS" -> {
                val raw = inputFile.readBytes().toString(Charsets.ISO_8859_1)
                val urls = Regex("https?://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+").findAll(raw).map { it.value }.distinct().toList()
                val emails = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").findAll(raw).map { it.value }.distinct().toList()
                val report = buildString {
                    appendLine("PDF STRING & LINK SCAN")
                    appendLine("File: ${inputFile.name}")
                    appendLine("Links Found (${urls.size}):")
                    if (urls.isEmpty()) appendLine("  (No plaintext URLs detected)") else urls.forEach { appendLine("  • $it") }
                    appendLine("Emails Found (${emails.size}):")
                    if (emails.isEmpty()) appendLine("  (No plaintext emails detected)") else emails.forEach { appendLine("  • $it") }
                }
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName("extracted_links", "txt"))
                out.writeText(report)
                ToolExecutionResult(out, "text/plain", 0, orig, out.length(), "Found ${urls.size} link(s) and ${emails.size} email(s).", reportText = report)
            }
            else -> {
                val report = buildAuditReport(inputFile, op.mode)
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName("pdf_report", "txt"))
                out.writeText(report)
                ToolExecutionResult(out, "text/plain", PdfGraphicsHelpers.getPdfPageCount(inputFile), orig, out.length(), "Generated technical PDF audit report.", reportText = report)
            }
        }
    }

    private fun executeUtility(
        context: Context,
        op: ToolActionSpec.UtilityOp,
        pdfFiles: List<File>,
        param1: String,
        param2: String
    ): ToolExecutionResult {
        val dir = PdfGraphicsHelpers.outputDir(context)
        return when (op.mode) {
            "QR_POSTER", "QR_SHEET", "LEGAL_COVER", "FAX_COVER", "TRANSMITTAL" -> {
                val (file, pages) = PdfTemplateGenerator.generateFromTextOrTemplate(context, op.mode, param1, param2)
                ToolExecutionResult(file, "application/pdf", pages, 0L, file.length(), "Generated ${op.mode.replace('_', ' ').lowercase()} PDF.")
            }
            "QUICK_VIEW", "RENAME_COPY" -> {
                val src = pdfFiles.first()
                val name = if (op.mode == "RENAME_COPY" && param1.isNotBlank()) param1 else src.nameWithoutExtension
                val dst = File(dir, PdfGraphicsHelpers.uniqueFileName(name, "pdf"))
                src.copyTo(dst, overwrite = true)
                ToolExecutionResult(dst, "application/pdf", PdfGraphicsHelpers.getPdfPageCount(dst), src.length(), dst.length(), "Ready in Vault: ${dst.name}")
            }
            "COMPARE_SIDE" -> {
                val f1 = pdfFiles[0]
                val f2 = pdfFiles.getOrElse(1) { f1 }
                val outDoc = PdfDocument()
                var count = 0
                ParcelFileDescriptor.open(f1, ParcelFileDescriptor.MODE_READ_ONLY).use { p1 ->
                    ParcelFileDescriptor.open(f2, ParcelFileDescriptor.MODE_READ_ONLY).use { p2 ->
                        PdfRenderer(p1).use { r1 ->
                            PdfRenderer(p2).use { r2 ->
                                val maxP = max(r1.pageCount, r2.pageCount)
                                for (i in 0 until maxP) {
                                    count++
                                    val page = outDoc.startPage(PdfDocument.PageInfo.Builder(842, 595, count).create())
                                    val c = page.canvas
                                    c.drawColor(Color.parseColor("#F5F2EB"))
                                    if (i < r1.pageCount) {
                                        val b1 = PdfPageOperations.renderRendererPage(r1, i, 1.3f)
                                        PdfGraphicsHelpers.drawFitBitmap(c, b1, RectF(20f, 36f, 410f, 575f))
                                        b1.recycle()
                                    }
                                    if (i < r2.pageCount) {
                                        val b2 = PdfPageOperations.renderRendererPage(r2, i, 1.3f)
                                        PdfGraphicsHelpers.drawFitBitmap(c, b2, RectF(432f, 36f, 822f, 575f))
                                        b2.recycle()
                                    }
                                    val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
                                    c.drawText("DOCUMENT A — Page ${i + 1}", 22f, 24f, lbl)
                                    c.drawText("DOCUMENT B — Page ${i + 1}", 434f, 24f, lbl)
                                    outDoc.finishPage(page)
                                }
                            }
                        }
                    }
                }
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName("compare_diff", "pdf"))
                PdfGraphicsHelpers.writePdfDocument(outDoc, out)
                ToolExecutionResult(out, "application/pdf", count, f1.length() + f2.length(), out.length(), "Built $count-page side-by-side comparison PDF.")
            }
            "SECURITY_COVER", "NO_DISTRIBUTE", "OWNER_SEAL", "QR_STAMP", "SIG_BOX", "INITIALS_BOX" -> {
                val src = pdfFiles.first()
                val outDoc = PdfDocument()
                var count = 0
                if (op.mode == "SECURITY_COVER") {
                    count++
                    val cover = outDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, count).create())
                    val cc = cover.canvas
                    cc.drawColor(Color.parseColor("#17161B"))
                    cc.drawRect(36f, 36f, 559f, 806f, Paint().apply { color = Color.parseColor("#C9312B"); style = Paint.Style.STROKE; strokeWidth = 4f })
                    cc.drawText("RESTRICTED DOCUMENT", 297f, 320f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF6B61"); textSize = 28f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD })
                    cc.drawText(param1.ifBlank { "AUTHORIZED PERSONNEL ONLY" }.take(44), 297f, 376f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 14f; textAlign = Paint.Align.CENTER })
                    cc.drawText("Protected via PDF Krushna Tools", 297f, 750f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 11f; textAlign = Paint.Align.CENTER })
                    outDoc.finishPage(cover)
                }
                ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        val total = r.pageCount
                        for (i in 0 until total) {
                            val bmp = PdfPageOperations.renderRendererPage(r, i, 1.5f)
                            val w = max(200, (bmp.width / 1.5f).toInt())
                            val h = max(200, (bmp.height / 1.5f).toInt())
                            count++
                            val page = outDoc.startPage(PdfDocument.PageInfo.Builder(w, h, count).create())
                            val c = page.canvas
                            c.drawColor(Color.WHITE)
                            PdfGraphicsHelpers.drawFitBitmap(c, bmp, RectF(0f, 0f, w.toFloat(), h.toFloat()))
                            when (op.mode) {
                                "NO_DISTRIBUTE" -> {
                                    c.drawRect(0f, h - 26f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.parseColor("#C9312B") })
                                    c.drawText("STRICTLY CONFIDENTIAL — DO NOT DISTRIBUTE", w / 2f, h - 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 10f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD })
                                }
                                "OWNER_SEAL" -> {
                                    c.drawText(param1.ifBlank { "© Krushna Studio" }.take(36), w - 20f, h - 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E6B74"); textSize = 10f; textAlign = Paint.Align.RIGHT; typeface = Typeface.DEFAULT_BOLD })
                                }
                                "QR_STAMP" -> {
                                    val qrBox = RectF(w - 92f, h - 92f, w - 18f, h - 18f)
                                    PdfGraphicsHelpers.drawQrMatrix(c, param1.ifBlank { "https://pdfkrushna.tools" }, qrBox)
                                }
                                "SIG_BOX" -> if (i == total - 1) {
                                    val box = RectF(w - 220f, h - 96f, w - 28f, h - 24f)
                                    c.drawRoundRect(box, 6f, 6f, Paint().apply { color = Color.parseColor("#FBF8F3") })
                                    c.drawRoundRect(box, 6f, 6f, Paint().apply { color = Color.parseColor("#17161B"); style = Paint.Style.STROKE; strokeWidth = 1.4f })
                                    c.drawLine(box.left + 12f, box.bottom - 26f, box.right - 12f, box.bottom - 26f, Paint().apply { color = Color.DKGRAY })
                                    c.drawText(param1.ifBlank { "Authorized Signatory" }.take(26), box.left + 12f, box.bottom - 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 9.5f })
                                }
                                "INITIALS_BOX" -> {
                                    val box = RectF(w - 110f, h - 42f, w - 18f, h - 14f)
                                    c.drawRect(box, Paint().apply { color = Color.WHITE })
                                    c.drawRect(box, Paint().apply { color = Color.DKGRAY; style = Paint.Style.STROKE; strokeWidth = 1f })
                                    c.drawText("Initials:", box.left + 6f, box.centerY() + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 9f })
                                }
                            }
                            outDoc.finishPage(page)
                            bmp.recycle()
                        }
                    }
                }
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "pdf"))
                PdfGraphicsHelpers.writePdfDocument(outDoc, out)
                ToolExecutionResult(out, "application/pdf", count, src.length(), out.length(), "Updated $count page(s) with ${op.mode.replace('_', ' ').lowercase()}.")
            }
            else -> {
                val src = pdfFiles.first()
                val report = buildAuditReport(src, op.mode)
                val out = File(dir, PdfGraphicsHelpers.uniqueFileName(op.mode.lowercase(), "txt"))
                out.writeText(report)
                ToolExecutionResult(out, "text/plain", PdfGraphicsHelpers.getPdfPageCount(src), src.length(), out.length(), "Inspection complete — report saved.", reportText = report)
            }
        }
    }

    private fun buildAuditReport(file: File, mode: String): String {
        val dims = PdfGraphicsHelpers.getPdfPageDimensions(file)
        val sha256 = PdfGraphicsHelpers.computeDigest(file, "SHA-256")
        val md5 = PdfGraphicsHelpers.computeDigest(file, "MD5")
        val avgKb = if (dims.isNotEmpty()) (file.length() / 1024.0) / dims.size else 0.0
        return buildString {
            appendLine("=== PDF KRUSHNA INSPECTOR ($mode) ===")
            appendLine("File Name   : ${file.name}")
            appendLine("File Size   : ${PdfGraphicsHelpers.formatBytes(file.length())} (${file.length()} bytes)")
            appendLine("Total Pages : ${dims.size}")
            appendLine("Avg / Page  : ${String.format(Locale.US, "%.1f KB", avgKb)}")
            appendLine()
            if (mode in setOf("SHA256", "INSPECTOR", "AUDIT_TXT")) {
                appendLine("SHA-256 Digest:")
                appendLine(sha256)
                appendLine()
            }
            if (mode in setOf("MD5", "INSPECTOR", "AUDIT_TXT")) {
                appendLine("MD5 Fingerprint:")
                appendLine(md5)
                appendLine()
            }
            appendLine("Page Dimensions & Aspect Ratios:")
            dims.forEachIndexed { idx, (w, h) ->
                val orient = if (w > h) "Landscape" else if (h > w) "Portrait" else "Square"
                val ratio = String.format(Locale.US, "%.2f", w.toFloat() / max(1, h))
                appendLine("  Page ${idx + 1}: ${w}×${h} pt  [$orient • ratio $ratio]")
            }
        }
    }

    private fun createDemoArtworkBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FBF8F3"))
        c.drawRect(0f, 0f, 1080f, 340f, Paint().apply { color = Color.parseColor("#0E6B74") })
        c.drawCircle(860f, 340f, 160f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C9312B") })
        c.drawText("KRUSHNA PHOTO SHEET", 72f, 200f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 56f; typeface = Typeface.DEFAULT_BOLD })
        c.drawText("Sample Studio Visual • Ready for PDF Export", 72f, 480f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#17161B"); textSize = 36f })
        return bmp
    }
}
