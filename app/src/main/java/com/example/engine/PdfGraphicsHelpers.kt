package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object PdfGraphicsHelpers {

    fun outputDir(context: Context): File =
        File(context.filesDir, "krushna_outputs").apply { if (!exists()) mkdirs() }

    fun tempDir(context: Context): File =
        File(context.cacheDir, "krushna_tmp").apply { if (!exists()) mkdirs() }

    fun uniqueFileName(prefix: String, ext: String): String {
        val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())
        val safe = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).trim('_').ifBlank { "KrushnaDoc" }
        return "${safe}_$stamp.$ext"
    }

    fun copyUriToTempFile(context: Context, uri: Uri, prefix: String = "input"): File {
        val out = File(tempDir(context), "${prefix}_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to open selected file")
        return out
    }

    fun getPdfPageCount(file: File): Int {
        if (!file.exists() || !file.name.endsWith(".pdf", ignoreCase = true)) return 0
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }.getOrDefault(0)
    }

    fun getPdfPageDimensions(file: File): List<Pair<Int, Int>> {
        val list = mutableListOf<Pair<Int, Int>>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        list.add(page.width to page.height)
                    }
                }
            }
        }
        return list
    }

    fun renderSinglePage(file: File, pageIndex: Int, scale: Float = 1.5f): Bitmap {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val idx = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                renderer.openPage(idx).use { page ->
                    val w = max(1, (page.width * scale).toInt().coerceAtMost(2400))
                    val h = max(1, (page.height * scale).toInt().coerceAtMost(3200))
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    canvas.drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bmp
                }
            }
        }
    }

    fun writePdfDocument(doc: PdfDocument, dest: File): File {
        FileOutputStream(dest).use { doc.writeTo(it) }
        doc.close()
        return dest
    }

    fun computeDigest(file: File, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm)
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read > 0) {
                md.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    fun applyColorFilter(source: Bitmap, filterId: String): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cm = buildColorMatrix(filterId)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    fun buildColorMatrix(filterId: String): ColorMatrix = when (filterId) {
        "DARK_INVERT" -> ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 245f,
                0f, -1f, 0f, 0f, 245f,
                0f, 0f, -1f, 0f, 250f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "SEPIA" -> ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "WARM_CREAM" -> ColorMatrix(
            floatArrayOf(
                1.00f, 0f, 0f, 0f, 4f,
                0f, 0.97f, 0f, 0f, 2f,
                0f, 0f, 0.87f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "BLUEPRINT" -> ColorMatrix(
            floatArrayOf(
                -0.85f, 0f, 0f, 0f, 230f,
                0f, -0.55f, 0f, 0f, 200f,
                0f, 0f, -0.15f, 0f, 175f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "COOL_SLATE" -> ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, 0f,
                0f, 0.95f, 0f, 0f, 4f,
                0f, 0f, 1.04f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "SEPIA_HC" -> ColorMatrix(
            floatArrayOf(
                0.55f, 0.90f, 0.22f, 0f, -35f,
                0.45f, 0.80f, 0.18f, 0f, -32f,
                0.30f, 0.60f, 0.14f, 0f, -30f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "VIVID" -> ColorMatrix().apply { setSaturation(1.45f) }
        "PASTEL" -> ColorMatrix(
            floatArrayOf(
                0.82f, 0.10f, 0.08f, 0f, 32f,
                0.08f, 0.84f, 0.08f, 0f, 32f,
                0.08f, 0.10f, 0.82f, 0f, 34f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "MONO_NAVY" -> ColorMatrix(
            floatArrayOf(
                0.22f, 0.55f, 0.10f, 0f, 15f,
                0.24f, 0.60f, 0.12f, 0f, 24f,
                0.35f, 0.72f, 0.20f, 0f, 55f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "MONO_TEAL" -> ColorMatrix(
            floatArrayOf(
                0.18f, 0.52f, 0.12f, 0f, 10f,
                0.30f, 0.68f, 0.16f, 0f, 36f,
                0.32f, 0.70f, 0.18f, 0f, 42f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "MONO_CRIMSON" -> ColorMatrix(
            floatArrayOf(
                0.45f, 0.72f, 0.18f, 0f, 38f,
                0.22f, 0.50f, 0.10f, 0f, 8f,
                0.20f, 0.45f, 0.10f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "NEWSPAPER" -> ColorMatrix(
            floatArrayOf(
                0.35f, 0.65f, 0.12f, 0f, -15f,
                0.34f, 0.64f, 0.12f, 0f, -16f,
                0.30f, 0.58f, 0.10f, 0f, -24f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "PHOTOCOPY", "BW_SCAN", "THRESHOLD" -> ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        2.2f, 0f, 0f, 0f, -165f,
                        0f, 2.2f, 0f, 0f, -165f,
                        0f, 0f, 2.2f, 0f, -165f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        "LINE_INK", "HIGH_CONTRAST", "CLARITY" -> ColorMatrix(
            floatArrayOf(
                1.45f, 0f, 0f, 0f, -55f,
                0f, 1.45f, 0f, 0f, -55f,
                0f, 0f, 1.45f, 0f, -55f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "SUNSET" -> ColorMatrix(
            floatArrayOf(
                1.05f, 0f, 0f, 0f, 12f,
                0f, 0.94f, 0f, 0f, 2f,
                0f, 0f, 0.80f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "PARCHMENT" -> ColorMatrix(
            floatArrayOf(
                0.96f, 0.04f, 0f, 0f, 4f,
                0.02f, 0.92f, 0f, 0f, -2f,
                0f, 0.02f, 0.76f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "HIGH_KEY", "CLEAN_WHITE", "BRIGHTEN" -> ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 26f,
                0f, 1.12f, 0f, 0f, 26f,
                0f, 0f, 1.12f, 0f, 26f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "INK_SAVER" -> ColorMatrix(
            floatArrayOf(
                0.78f, 0f, 0f, 0f, 56f,
                0f, 0.78f, 0f, 0f, 56f,
                0f, 0f, 0.78f, 0f, 56f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "DIMMED" -> ColorMatrix(
            floatArrayOf(
                0.78f, 0f, 0f, 0f, 0f,
                0f, 0.78f, 0f, 0f, 0f,
                0f, 0f, 0.78f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "MUTED_50", "DENOISE", "SOFT_GLARE" -> ColorMatrix().apply { setSaturation(0.5f) }
        "AMBER_FILTER" -> ColorMatrix(
            floatArrayOf(
                1.02f, 0f, 0f, 0f, 8f,
                0f, 0.92f, 0f, 0f, 0f,
                0f, 0f, 0.72f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "GRAYSCALE" -> ColorMatrix().apply { setSaturation(0f) }
        else -> ColorMatrix()
    }

    /**
     * Draws a crisp 21x21 QR-style matrix with canonical 7x7 finder patterns and
     * SHA-256 derived deterministic payload modules.
     */
    fun drawQrMatrix(canvas: Canvas, payload: String, bounds: RectF, inkColor: Int = Color.BLACK) {
        val size = 21
        val cell = min(bounds.width(), bounds.height()) / size
        val startX = bounds.left + (bounds.width() - cell * size) / 2f
        val startY = bounds.top + (bounds.height() - cell * size) / 2f

        val bgPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        canvas.drawRect(bounds, bgPaint)

        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
        val inkPaint = Paint().apply { color = inkColor; style = Paint.Style.FILL; isAntiAlias = false }

        fun isFinderArea(r: Int, c: Int): Boolean {
            val topLeft = r < 8 && c < 8
            val topRight = r < 8 && c >= size - 8
            val bottomLeft = r >= size - 8 && c < 8
            return topLeft || topRight || bottomLeft
        }

        fun drawFinder(row0: Int, col0: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val outer = r == 0 || r == 6 || c == 0 || c == 6
                    val inner = r in 2..4 && c in 2..4
                    if (outer || inner) {
                        canvas.drawRect(
                            startX + (col0 + c) * cell,
                            startY + (row0 + r) * cell,
                            startX + (col0 + c + 1) * cell,
                            startY + (row0 + r + 1) * cell,
                            inkPaint
                        )
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFinderArea(r, c)) continue
                val filled = if (r == 6 || c == 6) {
                    (r + c) % 2 == 0
                } else {
                    val b = digest[(bitIdx / 8) % digest.size].toInt()
                    val bit = (b shr (bitIdx % 8)) and 1
                    bitIdx++
                    bit == 1 || ((r * 7 + c * 13 + payload.length) % 5 == 0)
                }
                if (filled) {
                    canvas.drawRect(
                        startX + c * cell,
                        startY + r * cell,
                        startX + (c + 1) * cell,
                        startY + (r + 1) * cell,
                        inkPaint
                    )
                }
            }
        }
    }

    /**
     * Generates a rich, polished 4-page demo PDF so users can try every PDF tool immediately.
     */
    fun createDemoSamplePdf(context: Context, variant: Int = 1): File {
        val doc = PdfDocument()
        val w = 595
        val h = 842
        val primary = if (variant == 1) Color.parseColor("#C9312B") else Color.parseColor("#0E6B74")
        val darkInk = Color.parseColor("#17161B")
        val mutedInk = Color.parseColor("#5B5866")

        for (pageNum in 1..4) {
            val pageInfo = PdfDocument.PageInfo.Builder(w, h, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FCFBF8"))

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
            canvas.drawRect(0f, 0f, w.toFloat(), 96f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FDE8E7")
                textSize = 11f
            }
            canvas.drawText(
                if (variant == 1) "PDF KRUSHNA TOOLS — STUDIO SAMPLE" else "PARTNER BRIEF — DOCUMENT B",
                42f, 48f, titlePaint
            )
            canvas.drawText("Page $pageNum of 4 • A4 Standard Format • Precision Vector Print Sheet", 42f, 72f, subPaint)

            val h2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 19f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 12.5f
            }

            val sectionTitles = listOf(
                "01. Executive Document Overview",
                "02. Quarterly Performance Metrics",
                "03. Design & Print Specifications",
                "04. Sign-Off & Archival Verification"
            )
            canvas.drawText(sectionTitles[pageNum - 1], 42f, 148f, h2)

            val rulePaint = Paint().apply { color = primary; strokeWidth = 2.5f }
            canvas.drawLine(42f, 160f, 190f, 160f, rulePaint)

            val paragraphs = listOf(
                "This sample PDF was crafted inside PDF Krushna Tools so you can immediately test merging, splitting, rotating, watermarking, compressing, color filters, resizing, and inspection.",
                "Every page contains crisp headings, structured data cards, vector charts, and subtle typographic hierarchy to clearly demonstrate transformations.",
                "Website reference: https://pdfkrushna.tools  •  Studio Contact: studio@pdfkrushna.tools"
            )
            var y = 195f
            paragraphs.forEach { para ->
                val words = para.split(" ")
                var line = ""
                for (word in words) {
                    val test = if (line.isEmpty()) word else "$line $word"
                    if (body.measureText(test) > w - 84f) {
                        canvas.drawText(line, 42f, y, body)
                        y += 20f
                        line = word
                    } else {
                        line = test
                    }
                }
                if (line.isNotEmpty()) {
                    canvas.drawText(line, 42f, y, body)
                    y += 28f
                }
            }

            // Visual chart/card block unique per page
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E3DDD5")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val cardRect = RectF(42f, y + 12f, w - 42f, y + 250f)
            canvas.drawRoundRect(cardRect, 14f, 14f, cardPaint)
            canvas.drawRoundRect(cardRect, 14f, 14f, strokePaint)

            val barColors = listOf(
                Color.parseColor("#C9312B"),
                Color.parseColor("#0E6B74"),
                Color.parseColor("#D9822B"),
                Color.parseColor("#4F46E5"),
                Color.parseColor("#059669")
            )
            val baseY = cardRect.bottom - 36f
            for (b in 0..4) {
                val bh = 48f + ((pageNum * 27 + b * 31) % 120)
                val bx = cardRect.left + 36f + b * 92f
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColors[b] }
                canvas.drawRoundRect(RectF(bx, baseY - bh, bx + 52f, baseY), 6f, 6f, bp)
                val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 10f }
                canvas.drawText("Q${b + 1} • P$pageNum", bx + 4f, baseY + 18f, lbl)
            }

            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 10f }
            canvas.drawText("PDF Krushna Tools • Sample Sheet #$pageNum", 42f, h - 32f, footPaint)
            doc.finishPage(page)
        }

        val dest = File(tempDir(context), "Krushna_Sample_${variant}_${System.currentTimeMillis()}.pdf")
        return writePdfDocument(doc, dest)
    }

    fun drawFitBitmap(canvas: Canvas, bmp: Bitmap, target: RectF, paint: Paint? = null) {
        val scale = min(target.width() / bmp.width.toFloat(), target.height() / bmp.height.toFloat())
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = target.left + (target.width() - dw) / 2f
        val top = target.top + (target.height() - dh) / 2f
        val dst = RectF(left, top, left + dw, top + dh)
        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dst, paint ?: Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
