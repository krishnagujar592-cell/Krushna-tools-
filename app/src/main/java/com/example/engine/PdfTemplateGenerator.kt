package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

object PdfTemplateGenerator {

    private val crimson = Color.parseColor("#C9312B")
    private val teal = Color.parseColor("#0E6B74")
    private val ochre = Color.parseColor("#D9822B")
    private val ink = Color.parseColor("#17161B")
    private val muted = Color.parseColor("#5C5A66")
    private val lineGray = Color.parseColor("#D9D3C7")
    private val tintBg = Color.parseColor("#F7F3EC")

    fun generateFromTextOrTemplate(
        context: Context,
        mode: String,
        titleInput: String,
        bodyInput: String
    ): Pair<File, Int> {
        val title = titleInput.ifBlank { "PDF Krushna Document" }
        val body = bodyInput.ifBlank { "Created offline with PDF Krushna Tools." }
        val doc = PdfDocument()

        val isLandscape = mode in setOf("CERTIFICATE", "CALENDAR", "GANTT", "STORYBOARD", "MEAL_PLAN")
        val w = if (isLandscape) 842 else 595
        val h = if (isLandscape) 595 else 842

        var pagesCreated = 1
        when (mode) {
            "PLAIN_TEXT", "MARKDOWN", "CODE_DOC", "LETTERHEAD", "RESUME", "MEETING", "CHECKLIST" -> {
                pagesCreated = drawPaginatedTextDoc(doc, mode, title, body, w, h)
            }
            "CSV_TABLE" -> drawCsvTable(doc, title, body, w, h)
            "INVOICE", "QUOTATION", "PURCHASE_ORDER" -> drawInvoiceLike(doc, mode, title, body, w, h)
            "RECEIPT" -> drawReceipt(doc, title, body, w, h)
            "CERTIFICATE" -> drawCertificate(doc, title, body, w, h)
            "FLASHCARDS" -> drawFlashcards(doc, title, body, w, h)
            "GRAPH_PAPER" -> drawGridSheet(doc, title, "GRAPH", w, h)
            "LINED_PAPER" -> drawGridSheet(doc, title, "LINED", w, h)
            "DOT_GRID" -> drawGridSheet(doc, title, "DOT", w, h)
            "ISOMETRIC" -> drawGridSheet(doc, title, "ISO", w, h)
            "HEX_GRID" -> drawGridSheet(doc, title, "HEX", w, h)
            "MUSIC_STAFF" -> drawGridSheet(doc, title, "MUSIC", w, h)
            "CALENDAR" -> drawCalendar(doc, title, w, h)
            "TIMEBLOCK" -> drawTimeblock(doc, title, w, h)
            "HABIT" -> drawHabitTracker(doc, title, w, h)
            "BUDGET", "EXPENSE", "WORKOUT", "ATTENDANCE", "SIGNIN", "CALL_LOG", "INVENTORY" -> {
                drawStructuredLedger(doc, mode, title, w, h)
            }
            "GANTT" -> drawGantt(doc, title, w, h)
            "CORNELL" -> drawCornell(doc, title, w, h)
            "STORYBOARD" -> drawStoryboard(doc, title, w, h)
            "WIREFRAME" -> drawWireframe(doc, title, w, h)
            "PACKING" -> drawPackingList(doc, title, w, h)
            "MEAL_PLAN" -> drawMealPlanner(doc, title, w, h)
            "QR_POSTER" -> drawQrPoster(doc, title, body, w, h)
            "QR_SHEET" -> drawQrLabelSheet(doc, title, body, w, h)
            "LEGAL_COVER", "FAX_COVER", "TRANSMITTAL" -> drawBusinessCover(doc, mode, title, body, w, h)
            else -> drawPaginatedTextDoc(doc, "PLAIN_TEXT", title, body, w, h)
        }

        val outFile = File(
            PdfGraphicsHelpers.outputDir(context),
            PdfGraphicsHelpers.uniqueFileName(mode.lowercase(), "pdf")
        )
        PdfGraphicsHelpers.writePdfDocument(doc, outFile)
        return outFile to pagesCreated
    }

    private fun drawPaginatedTextDoc(
        doc: PdfDocument,
        mode: String,
        title: String,
        body: String,
        w: Int,
        h: Int
    ): Int {
        val isCode = mode == "CODE_DOC"
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = if (isCode) 10.5f else 12f
            typeface = if (isCode) Typeface.MONOSPACE else Typeface.SANS_SERIF
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxLineW = w - 96f
        val wrappedLines = mutableListOf<Pair<String, String>>() // type, text

        body.lines().forEachIndexed { idx, raw ->
            val trimmed = raw.trimEnd()
            val tag = when {
                mode == "CHECKLIST" && trimmed.isNotBlank() -> "CHECK"
                mode == "MARKDOWN" && trimmed.startsWith("#") -> "HEAD"
                isCode -> "CODE"
                else -> "BODY"
            }
            val clean = when (tag) {
                "HEAD" -> trimmed.trimStart('#', ' ')
                "CODE" -> "%02d | %s".format(idx + 1, trimmed)
                else -> trimmed
            }
            if (clean.isEmpty()) {
                wrappedLines.add("SPACE" to "")
            } else {
                val p = if (tag == "HEAD") headingPaint else bodyPaint
                val words = clean.split(" ")
                var cur = ""
                for (word in words) {
                    val candidate = if (cur.isEmpty()) word else "$cur $word"
                    if (p.measureText(candidate) > maxLineW && cur.isNotEmpty()) {
                        wrappedLines.add(tag to cur)
                        cur = word
                    } else {
                        cur = candidate
                    }
                }
                if (cur.isNotEmpty()) wrappedLines.add(tag to cur)
            }
        }

        var pageNum = 1
        var lineIdx = 0
        while (lineIdx < wrappedLines.size || pageNum == 1) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNum).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            var y = 60f
            if (pageNum == 1) {
                val bannerColor = when (mode) {
                    "RESUME" -> teal
                    "CODE_DOC" -> ink
                    else -> crimson
                }
                c.drawRect(0f, 0f, w.toFloat(), 88f, Paint().apply { color = bannerColor })
                c.drawText(
                    title.take(46),
                    42f,
                    48f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 20f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                )
                c.drawText(
                    "PDF Krushna Tools • ${mode.replace('_', ' ')}",
                    42f,
                    70f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6E6E6"); textSize = 10f }
                )
                y = 122f
            }

            if (isCode) {
                c.drawRoundRect(
                    RectF(36f, y - 18f, w - 36f, h - 54f),
                    10f, 10f,
                    Paint().apply { color = Color.parseColor("#F5F4F8") }
                )
            }

            while (lineIdx < wrappedLines.size && y < h - 68f) {
                val (tag, text) = wrappedLines[lineIdx]
                when (tag) {
                    "SPACE" -> y += 12f
                    "HEAD" -> {
                        y += 6f
                        c.drawText(text, 44f, y, headingPaint)
                        y += 24f
                    }
                    "CHECK" -> {
                        val boxPaint = Paint().apply {
                            color = teal
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f
                        }
                        c.drawRect(44f, y - 11f, 57f, y + 2f, boxPaint)
                        c.drawText(text, 68f, y, bodyPaint)
                        y += 24f
                    }
                    else -> {
                        c.drawText(text, 46f, y, bodyPaint)
                        y += if (isCode) 17f else 20f
                    }
                }
                lineIdx++
            }

            c.drawText(
                "Page $pageNum",
                w - 86f,
                h - 28f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 10f }
            )
            doc.finishPage(page)
            if (lineIdx >= wrappedLines.size) break
            pageNum++
        }
        return pageNum
    }

    private fun drawCsvTable(doc: PdfDocument, title: String, csv: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Structured CSV Data Table", teal)

        val rows = csv.lines().filter { it.isNotBlank() }.map { it.split(",").map(String::trim) }
        val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val tableLeft = 36f
        val tableWidth = w - 72f
        val colW = tableWidth / colCount
        var y = 122f

        val cellText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11f }
        val headText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }

        rows.forEachIndexed { rIdx, cols ->
            if (y > h - 60f) return@forEachIndexed
            val rowRect = RectF(tableLeft, y, tableLeft + tableWidth, y + 28f)
            if (rIdx == 0) {
                c.drawRect(rowRect, Paint().apply { color = ink })
            } else if (rIdx % 2 == 0) {
                c.drawRect(rowRect, Paint().apply { color = tintBg })
            }
            c.drawRect(rowRect, border)
            for (colIdx in 0 until colCount) {
                val cellVal = cols.getOrNull(colIdx).orEmpty().take(20)
                c.drawText(cellVal, tableLeft + colIdx * colW + 8f, y + 18f, if (rIdx == 0) headText else cellText)
            }
            y += 28f
        }
        doc.finishPage(page)
    }

    private fun drawInvoiceLike(doc: PdfDocument, mode: String, title: String, itemsRaw: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val label = when (mode) {
            "QUOTATION" -> "PROFORMA QUOTATION"
            "PURCHASE_ORDER" -> "PURCHASE ORDER"
            else -> "OFFICIAL INVOICE"
        }
        drawHeaderBar(c, w, label, title, crimson)

        val colHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
        }
        val rowTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11.5f }
        var y = 132f
        c.drawRect(40f, y, w - 40f, y + 28f, Paint().apply { color = ink })
        c.drawText("#", 52f, y + 18f, colHead)
        c.drawText("Description", 88f, y + 18f, colHead)
        c.drawText("Amount", w - 125f, y + 18f, colHead)
        y += 28f

        var grandTotal = 0.0
        val lines = itemsRaw.lines().filter { it.isNotBlank() }
        val entries = if (lines.isEmpty()) listOf("Studio Service:5000", "Production Print:2500") else lines
        entries.forEachIndexed { i, entry ->
            val parts = entry.split(":")
            val desc = parts.firstOrNull()?.trim().orEmpty()
            val amt = parts.getOrNull(1)?.replace(Regex("[^0-9.]"), "")?.toDoubleOrNull() ?: 0.0
            grandTotal += amt
            if (i % 2 == 1) c.drawRect(40f, y, w - 40f, y + 28f, Paint().apply { color = tintBg })
            c.drawText("${i + 1}", 52f, y + 19f, rowTxt)
            c.drawText(desc.take(44), 88f, y + 19f, rowTxt)
            c.drawText("Rs. %.2f".format(amt), w - 125f, y + 19f, rowTxt)
            c.drawLine(40f, y + 28f, w - 40f, y + 28f, Paint().apply { color = lineGray })
            y += 28f
        }

        y += 22f
        c.drawRoundRect(RectF(w - 240f, y, w - 40f, y + 48f), 8f, 8f, Paint().apply { color = tintBg })
        c.drawText(
            "TOTAL: Rs. %.2f".format(grandTotal),
            w - 222f,
            y + 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 15f; typeface = Typeface.DEFAULT_BOLD }
        )

        c.drawText(
            "Authorized Signatory: _______________________",
            42f,
            h - 72f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 11f }
        )
        doc.finishPage(page)
    }

    private fun drawReceipt(doc: PdfDocument, title: String, body: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, "PAYMENT RECEIPT", "Received From: $title", teal)

        val card = RectF(42f, 130f, w - 42f, 410f)
        c.drawRoundRect(card, 14f, 14f, Paint().apply { color = tintBg })
        c.drawRoundRect(card, 14f, 14f, Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1.5f })

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 13.5f }
        var y = 175f
        body.lines().forEach { line ->
            c.drawText(line, 66f, y, p)
            y += 30f
        }

        val stampRect = RectF(w - 210f, 330f, w - 66f, 385f)
        c.drawRoundRect(stampRect, 8f, 8f, Paint().apply { color = Color.parseColor("#059669"); style = Paint.Style.STROKE; strokeWidth = 3f })
        c.drawText(
            "PAID",
            stampRect.left + 44f,
            stampRect.top + 36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#059669"); textSize = 24f; typeface = Typeface.DEFAULT_BOLD }
        )
        doc.finishPage(page)
    }

    private fun drawCertificate(doc: PdfDocument, recipient: String, citation: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.parseColor("#FBF8F1"))

        val outer = Paint().apply { color = crimson; style = Paint.Style.STROKE; strokeWidth = 8f }
        val inner = Paint().apply { color = ochre; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        c.drawRect(28f, 28f, w - 28f, h - 28f, outer)
        c.drawRect(44f, 44f, w - 44f, h - 44f, inner)

        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = crimson
            textSize = 16f
            letterSpacing = 0.25f
            typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("CERTIFICATE OF ACHIEVEMENT", w / 2f, 128f, centerPaint)

        c.drawText(
            "PROUDLY PRESENTED TO",
            w / 2f,
            190f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = muted; textSize = 12f }
        )

        c.drawText(
            recipient.take(36),
            w / 2f,
            275f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                color = ink
                textSize = 42f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
        )
        c.drawLine(w / 2f - 180f, 296f, w / 2f + 180f, 296f, Paint().apply { color = ochre; strokeWidth = 2f })

        c.drawText(
            citation.take(86),
            w / 2f,
            356f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = ink; textSize = 15f }
        )

        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = muted; textSize = 11f }
        c.drawLine(140f, h - 110f, 320f, h - 110f, Paint().apply { color = ink; strokeWidth = 1.2f })
        c.drawText("Director Signature", 230f, h - 90f, sigPaint)
        c.drawLine(w - 320f, h - 110f, w - 140f, h - 110f, Paint().apply { color = ink; strokeWidth = 1.2f })
        c.drawText("Date of Award", w - 230f, h - 90f, sigPaint)
        doc.finishPage(page)
    }

    private fun drawFlashcards(doc: PdfDocument, title: String, body: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Cut-Along Dashed Study Flashcards", teal)

        val cards = body.lines().filter { it.isNotBlank() }.take(8)
        val dash = Paint().apply {
            color = muted
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        val cw = (w - 84f) / 2f
        val ch = (h - 160f) / 4f
        val frontP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
        val backP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11f }

        for (i in 0 until 8) {
            val r = i / 2
            val col = i % 2
            val left = 36f + col * (cw + 12f)
            val top = 114f + r * (ch + 8f)
            c.drawRect(left, top, left + cw, top + ch, dash)
            val item = cards.getOrNull(i) ?: "Term ${i + 1} | Definition ${i + 1}"
            val parts = item.split("|")
            c.drawText(parts.firstOrNull()?.trim().orEmpty().take(28), left + 14f, top + 34f, frontP)
            c.drawText(parts.getOrNull(1)?.trim().orEmpty().take(36), left + 14f, top + 64f, backP)
        }
        doc.finishPage(page)
    }

    private fun drawGridSheet(doc: PdfDocument, title: String, kind: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        c.drawText(title, 36f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 14f; typeface = Typeface.DEFAULT_BOLD })
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f }

        when (kind) {
            "GRAPH" -> {
                var x = 36f
                while (x <= w - 36f) { c.drawLine(x, 56f, x, h - 36f, p); x += 18f }
                var y = 56f
                while (y <= h - 36f) { c.drawLine(36f, y, w - 36f, y, p); y += 18f }
            }
            "LINED" -> {
                val marginP = Paint().apply { color = Color.parseColor("#F5B7B1"); strokeWidth = 1.4f }
                c.drawLine(78f, 56f, 78f, h - 36f, marginP)
                var y = 76f
                while (y <= h - 36f) { c.drawLine(36f, y, w - 36f, y, p); y += 24f }
            }
            "DOT" -> {
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8") }
                var y = 62f
                while (y <= h - 36f) {
                    var x = 36f
                    while (x <= w - 36f) { c.drawCircle(x, y, 1.3f, dotP); x += 18f }
                    y += 18f
                }
            }
            "ISO" -> {
                val step = 28f
                var x = -h.toFloat()
                while (x < w + h) {
                    c.drawLine(x, 56f, x + h * 1.732f, h - 36f, p)
                    c.drawLine(x, h - 36f, x + h * 1.732f, 56f, p)
                    x += step
                }
                var vx = 36f
                while (vx <= w - 36f) { c.drawLine(vx, 56f, vx, h - 36f, p); vx += step }
            }
            "HEX" -> {
                val r = 18f
                val dx = r * 1.5f
                val dy = r * 1.732f
                p.style = Paint.Style.STROKE
                var col = 0
                var cx = 54f
                while (cx < w - 42f) {
                    var cy = 72f + if (col % 2 == 1) dy / 2f else 0f
                    while (cy < h - 42f) {
                        for (i in 0 until 6) {
                            val a1 = Math.toRadians(60.0 * i)
                            val a2 = Math.toRadians(60.0 * (i + 1))
                            c.drawLine(
                                (cx + r * cos(a1)).toFloat(), (cy + r * sin(a1)).toFloat(),
                                (cx + r * cos(a2)).toFloat(), (cy + r * sin(a2)).toFloat(),
                                p
                            )
                        }
                        cy += dy
                    }
                    cx += dx
                    col++
                }
            }
            "MUSIC" -> {
                val staffP = Paint().apply { color = ink; strokeWidth = 0.9f }
                var top = 80f
                for (stave in 0 until 10) {
                    for (line in 0 until 5) {
                        c.drawLine(40f, top + line * 7f, w - 40f, top + line * 7f, staffP)
                    }
                    top += 72f
                }
            }
        }
        doc.finishPage(page)
    }

    private fun drawCalendar(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Monthly Wall Calendar Planner", crimson)

        val days = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        val left = 36f
        val top = 114f
        val colW = (w - 72f) / 7f
        val rowH = (h - 160f) / 5f
        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val dayHead = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 10f }

        days.forEachIndexed { i, d -> c.drawText(d, left + i * colW + 8f, top - 8f, dayHead) }
        var dayNum = 1
        for (r in 0 until 5) {
            for (col in 0 until 7) {
                val x = left + col * colW
                val y = top + r * rowH
                c.drawRect(x, y, x + colW, y + rowH, border)
                if (dayNum <= 31) {
                    c.drawText("$dayNum", x + 8f, y + 18f, numP)
                    dayNum++
                }
            }
        }
        doc.finishPage(page)
    }

    private fun drawTimeblock(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Hourly Timeblock & Top 3 Focus", teal)

        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD }
        var y = 114f
        for (hr in 6..21) {
            val hStr = if (hr < 12) "$hr:00 AM" else if (hr == 12) "12:00 PM" else "${hr - 12}:00 PM"
            c.drawText(hStr, 40f, y + 18f, lbl)
            c.drawRect(104f, y, 368f, y + 38f, border)
            y += 38f
        }
        c.drawRect(388f, 114f, w - 36f, 340f, border)
        c.drawText("TOP 3 PRIORITIES", 400f, 136f, lbl)
        c.drawRect(388f, 360f, w - 36f, y, border)
        c.drawText("NOTES & WINS", 400f, 382f, lbl)
        doc.finishPage(page)
    }

    private fun drawHabitTracker(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "7-Day Consistency Grid", ochre)

        val days = listOf("M", "T", "W", "T", "F", "S", "S")
        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("HABIT / ROUTINE", 42f, 128f, head)
        days.forEachIndexed { idx, d -> c.drawText(d, 286f + idx * 38f, 128f, head) }
        var y = 140f
        for (i in 1..14) {
            c.drawRect(36f, y, 266f, y + 42f, border)
            c.drawText("$i.", 46f, y + 25f, head)
            for (d in 0 until 7) {
                c.drawCircle(292f + d * 38f, y + 21f, 11f, border)
            }
            y += 42f
        }
        doc.finishPage(page)
    }

    private fun drawStructuredLedger(doc: PdfDocument, mode: String, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Printable ${mode.replace('_', ' ')} Sheet", teal)

        val headers = when (mode) {
            "BUDGET" -> listOf("Category", "Planned", "Actual", "Difference")
            "EXPENSE" -> listOf("Date", "Category", "Vendor", "Amount")
            "WORKOUT" -> listOf("Exercise", "Sets", "Reps", "Weight")
            "ATTENDANCE" -> listOf("ID", "Member Name", "Status", "Remarks")
            "SIGNIN" -> listOf("Full Name", "Company", "Time In", "Signature")
            "CALL_LOG" -> listOf("Caller", "Phone", "Purpose", "Follow-Up")
            else -> listOf("SKU", "Item Description", "Qty", "Notes")
        }
        val colW = (w - 72f) / headers.size
        var y = 118f
        c.drawRect(36f, y, w - 36f, y + 28f, Paint().apply { color = ink })
        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
        headers.forEachIndexed { idx, hText -> c.drawText(hText, 44f + idx * colW, y + 18f, headP) }
        y += 28f

        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        for (r in 0 until 21) {
            if (r % 2 == 1) c.drawRect(36f, y, w - 36f, y + 30f, Paint().apply { color = tintBg })
            for (col in headers.indices) {
                c.drawRect(36f + col * colW, y, 36f + (col + 1) * colW, y + 30f, border)
            }
            y += 30f
        }
        doc.finishPage(page)
    }

    private fun drawGantt(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "12-Week Project Gantt Chart", teal)

        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 10f; typeface = Typeface.DEFAULT_BOLD }
        val wkW = (w - 236f) / 12f
        c.drawText("MILESTONE / TASK", 40f, 124f, head)
        for (wk in 1..12) c.drawText("W$wk", 206f + (wk - 1) * wkW, 124f, head)
        var y = 136f
        for (r in 0 until 12) {
            c.drawRect(36f, y, 200f, y + 34f, border)
            for (wk in 0 until 12) {
                c.drawRect(200f + wk * wkW, y, 200f + (wk + 1) * wkW, y + 34f, border)
            }
            y += 34f
        }
        doc.finishPage(page)
    }

    private fun drawCornell(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Cornell Structured Study Sheet", crimson)

        val p = Paint().apply { color = ink; strokeWidth = 1.6f }
        c.drawLine(186f, 108f, 186f, h - 160f, p)
        c.drawLine(36f, h - 160f, w - 36f, h - 160f, p)
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("CUES & QUESTIONS", 42f, 126f, lbl)
        c.drawText("LECTURE NOTES", 200f, 126f, lbl)
        c.drawText("SUMMARY", 42f, h - 140f, lbl)

        val rule = Paint().apply { color = lineGray; strokeWidth = 0.9f }
        var y = 152f
        while (y < h - 170f) {
            c.drawLine(196f, y, w - 36f, y, rule)
            y += 26f
        }
        doc.finishPage(page)
    }

    private fun drawStoryboard(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "6-Panel 16:9 Storyboard", ink)
        val border = Paint().apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 1.6f }
        val fw = 236f
        val fh = 133f
        for (i in 0 until 6) {
            val col = i % 3
            val row = i / 3
            val x = 42f + col * (fw + 24f)
            val y = 118f + row * (fh + 86f)
            c.drawRect(x, y, x + fw, y + fh, border)
            c.drawText("SCENE ${i + 1}", x, y + fh + 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 10f; typeface = Typeface.DEFAULT_BOLD })
            c.drawLine(x, y + fh + 36f, x + fw, y + fh + 36f, Paint().apply { color = lineGray })
            c.drawLine(x, y + fh + 56f, x + fw, y + fh + 56f, Paint().apply { color = lineGray })
        }
        doc.finishPage(page)
    }

    private fun drawWireframe(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Mobile UI Wireframe Canvas", teal)
        val border = Paint().apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 2f }
        val dot = Paint().apply { color = lineGray }
        val pw = 156f
        val ph = 310f
        for (i in 0 until 3) {
            val x = 36f + i * (pw + 26f)
            val y = 138f
            c.drawRoundRect(RectF(x, y, x + pw, y + ph), 18f, 18f, border)
            c.drawRoundRect(RectF(x + 56f, y + 10f, x + pw - 56f, y + 16f), 3f, 3f, Paint().apply { color = muted })
            var gy = y + 32f
            while (gy < y + ph - 16f) {
                var gx = x + 14f
                while (gx < x + pw - 10f) { c.drawCircle(gx, gy, 1f, dot); gx += 14f }
                gy += 14f
            }
            c.drawText("Screen 0${i + 1}", x + 46f, y + ph + 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 11f })
        }
        doc.finishPage(page)
    }

    private fun drawPackingList(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Travel Packing Checklist", ochre)
        val sections = listOf("CLOTHING", "TECH & CHARGERS", "DOCUMENTS & IDS", "TOILETRIES & MISC")
        val box = Paint().apply { color = teal; style = Paint.Style.STROKE; strokeWidth = 1.2f }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 12f; typeface = Typeface.DEFAULT_BOLD }
        sections.forEachIndexed { i, sec ->
            val col = i % 2
            val row = i / 2
            val x = 40f + col * 270f
            val y0 = 126f + row * 330f
            c.drawText(sec, x, y0, head)
            for (line in 0 until 10) {
                val ly = y0 + 26f + line * 27f
                c.drawRect(x, ly - 10f, x + 12f, ly + 2f, box)
                c.drawLine(x + 20f, ly + 2f, x + 236f, ly + 2f, Paint().apply { color = lineGray })
            }
        }
        doc.finishPage(page)
    }

    private fun drawMealPlanner(doc: PdfDocument, title: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, title, "Weekly Nutrition & Grocery Planner", teal)
        val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD }
        var y = 120f
        days.forEach { d ->
            c.drawRect(36f, y, 100f, y + 60f, border)
            c.drawText(d, 52f, y + 34f, lbl)
            for (m in 0 until 3) {
                c.drawRect(100f + m * 170f, y, 270f + m * 170f, y + 60f, border)
            }
            y += 60f
        }
        c.drawRect(630f, 120f, w - 36f, y, border)
        c.drawText("GROCERY LIST", 646f, 144f, lbl)
        doc.finishPage(page)
    }

    private fun drawQrPoster(doc: PdfDocument, headline: String, payload: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.parseColor("#FBF8F3"))
        c.drawRect(0f, 0f, w.toFloat(), 150f, Paint().apply { color = crimson })
        c.drawText(
            headline.take(28),
            w / 2f,
            92f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = 32f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
            }
        )
        val frame = RectF(122f, 210f, w - 122f, 560f)
        c.drawRoundRect(frame, 20f, 20f, Paint().apply { color = Color.WHITE })
        c.drawRoundRect(frame, 20f, 20f, Paint().apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 3f })
        PdfGraphicsHelpers.drawQrMatrix(c, payload, RectF(156f, 244f, w - 156f, 526f), ink)
        c.drawText(
            payload.take(54),
            w / 2f,
            630f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; textSize = 15f; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE }
        )
        c.drawText(
            "Generated with PDF Krushna Tools",
            w / 2f,
            h - 46f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 11f; textAlign = Paint.Align.CENTER }
        )
        doc.finishPage(page)
    }

    private fun drawQrLabelSheet(doc: PdfDocument, caption: String, payload: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawHeaderBar(c, w, caption, "12-Up Printable QR Label Sheet", ink)
        val border = Paint().apply { color = lineGray; style = Paint.Style.STROKE; strokeWidth = 1f }
        val capP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 9.5f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        val cellW = (w - 84f) / 3f
        val cellH = (h - 150f) / 4f
        for (i in 0 until 12) {
            val col = i % 3
            val row = i / 3
            val x = 36f + col * (cellW + 6f)
            val y = 114f + row * (cellH + 6f)
            c.drawRect(x, y, x + cellW, y + cellH, border)
            val qrSize = minOf(cellW - 36f, cellH - 42f)
            val qx = x + (cellW - qrSize) / 2f
            PdfGraphicsHelpers.drawQrMatrix(c, "$payload-${i + 1}", RectF(qx, y + 10f, qx + qrSize, y + 10f + qrSize), ink)
            c.drawText("${caption.take(16)} #${i + 1}", x + cellW / 2f, y + cellH - 12f, capP)
        }
        doc.finishPage(page)
    }

    private fun drawBusinessCover(doc: PdfDocument, mode: String, title: String, body: String, w: Int, h: Int) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        val topTitle = when (mode) {
            "FAX_COVER" -> "FACSIMILE / DISPATCH COVER"
            "TRANSMITTAL" -> "DOCUMENT TRANSMITTAL SLIP"
            else -> "FORMAL LEGAL AGREEMENT"
        }
        drawHeaderBar(c, w, topTitle, "PDF Krushna Executive Stationery", ink)
        c.drawText(
            title.take(44),
            42f,
            190f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; textSize = 22f; typeface = Typeface.DEFAULT_BOLD }
        )
        c.drawLine(42f, 208f, w - 42f, 208f, Paint().apply { color = crimson; strokeWidth = 2f })
        var y = 252f
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 13f }
        body.lines().forEach {
            c.drawText(it, 42f, y, bp)
            y += 28f
        }
        c.drawRect(42f, h - 180f, w - 42f, h - 64f, Paint().apply { color = tintBg })
        c.drawText("CONFIDENTIALITY NOTICE: Intended solely for the named recipient.", 58f, h - 120f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 10.5f })
        doc.finishPage(page)
    }

    private fun drawHeaderBar(c: Canvas, w: Int, title: String, subtitle: String, color: Int) {
        c.drawRect(0f, 0f, w.toFloat(), 92f, Paint().apply { this.color = color })
        c.drawText(
            title.take(44),
            36f,
            46f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )
        c.drawText(
            subtitle.take(72),
            36f,
            70f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.parseColor("#ECECEC")
                textSize = 11f
            }
        )
    }
}
