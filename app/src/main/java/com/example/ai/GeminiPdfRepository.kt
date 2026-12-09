package com.example.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import kotlin.math.max
import kotlin.math.min

private const val TAG = "GeminiPdfRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ExtractedField(
    val label: String,
    val value: String
)

data class PageBreakdownItem(
    val pageNumber: Int,
    val heading: String,
    val details: String
)

data class PdfAiAnalysis(
    val documentTitle: String,
    val documentType: String,
    val languageDetected: String,
    val pagesScanned: Int,
    val executiveSummary: String,
    val extractedFields: List<ExtractedField>,
    val pageByPageBreakdown: List<PageBreakdownItem>,
    val keyPoints: List<String>,
    val warningsOrDeadlines: List<String>,
    val actionItems: List<String>,
    val recommendedToolKeywords: List<String>
)

data class AiChatMessage(
    val isUser: Boolean,
    val text: String
)

class GeminiPdfRepository {

    private val assistantSystemInstruction: Content = content {
        text(
            "You are the intelligent AI PDF Scanner & Assistant inside PDF Krushna Tools, an Android app with 200 PDF tools. " +
                "Inspect every detail visible on PDF pages thoroughly: names, dates, numbers, amounts, headings, tables, clauses, and visual charts. " +
                "Respond clearly, accurately, and thoroughly in the user's requested language (English, Marathi, or Hindi)."
        )
    }

    private val pdfDeepScanSchema: Schema = Schema.obj(
        properties = mapOf(
            "documentTitle" to Schema.string(description = "Exact or inferred title of the PDF document"),
            "documentType" to Schema.string(description = "Document category such as Invoice, Report, Contract, Resume, Certificate, Notes, Form, or Letter"),
            "languageDetected" to Schema.string(description = "Primary language(s) found inside the PDF"),
            "executiveSummary" to Schema.string(description = "Thorough 3-4 sentence explanation of what this PDF is about"),
            "extractedFields" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Field name such as Date, Author, Total Amount, Reference ID, Email, Organization, or Subject"),
                        "value" to Schema.string(description = "Exact extracted value from the PDF")
                    )
                ),
                description = "All important key-value entities, names, dates, amounts, IDs, links, and contact details extracted from the PDF"
            ),
            "pageByPageBreakdown" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "pageNumber" to Schema.integer(description = "1-based page number"),
                        "heading" to Schema.string(description = "Main topic or section title of this page"),
                        "details" to Schema.string(description = "Detailed explanation of text, data, tables, or visuals shown on this page")
                    )
                ),
                description = "Breakdown explaining what is on every scanned page"
            ),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 key facts and takeaways from the PDF"
            ),
            "warningsOrDeadlines" to Schema.array(
                items = Schema.string(),
                description = "Important dates, deadlines, clauses, missing fields, or alerts the user should notice"
            ),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "Recommended next steps based on the PDF"
            ),
            "recommendedToolKeywords" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 short keywords matching useful PDF tools such as compress, watermark, dark mode, merge, split, rotate, a4, or signature"
            )
        ),
        optionalProperties = listOf("warningsOrDeadlines", "actionItems")
    )

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createDeepScanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = pdfDeepScanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization ensures Firebase.ai is evaluated on first inference after App Check setup.
    private val primaryGeneralModel by lazy {
        createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackGeneralModel by lazy {
        createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryScanModel by lazy {
        createDeepScanModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackScanModel by lazy {
        createDeepScanModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzePdfStructured(pdfFile: File, outputLanguage: String = "English"): PdfAiAnalysis {
        val bitmaps = renderCompactPagesForAi(pdfFile, maxPages = 6)
        val scannedCount = bitmaps.size
        try {
            val prompt = content {
                bitmaps.forEach { image(it) }
                text(
                    "Perform a complete AI PDF scan of all $scannedCount attached page image(s). " +
                        "Extract EVERY important detail: document title, type, detected language, full summary, all key-value fields " +
                        "(names, dates, totals, IDs, emails, websites, headings, metrics), a page-by-page breakdown of every page, " +
                        "key takeaways, any warnings/deadlines, action items, and recommended PDF tools. " +
                        "Write all human-readable descriptions, summary, headings, details, key points, warnings, and action items in $outputLanguage " +
                        "(keep recommendedToolKeywords in short English keywords so tool matching works)."
                )
            }

            val jsonString = runWithFallback(
                primary = primaryScanModel,
                fallback = fallbackScanModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                throw IllegalStateException("Gemini returned an empty scan response.")
            }

            val json = JSONObject(jsonString)

            val extractedFields = buildList {
                val arr = json.optJSONArray("extractedFields")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val lbl = obj.optString("label").trim()
                        val v = obj.optString("value").trim()
                        if (lbl.isNotEmpty() && v.isNotEmpty()) add(ExtractedField(lbl, v))
                    }
                }
            }

            val pageBreakdown = buildList {
                val arr = json.optJSONArray("pageByPageBreakdown")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            PageBreakdownItem(
                                pageNumber = obj.optInt("pageNumber", i + 1),
                                heading = obj.optString("heading", "Page ${i + 1}"),
                                details = obj.optString("details", "")
                            )
                        )
                    }
                }
            }

            fun readStringList(key: String): List<String> = buildList {
                val arr = json.optJSONArray(key)
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }

            return PdfAiAnalysis(
                documentTitle = json.optString("documentTitle", pdfFile.nameWithoutExtension),
                documentType = json.optString("documentType", "PDF Document"),
                languageDetected = json.optString("languageDetected", "English"),
                pagesScanned = scannedCount,
                executiveSummary = json.optString("executiveSummary", ""),
                extractedFields = extractedFields,
                pageByPageBreakdown = pageBreakdown,
                keyPoints = readStringList("keyPoints"),
                warningsOrDeadlines = readStringList("warningsOrDeadlines"),
                actionItems = readStringList("actionItems"),
                recommendedToolKeywords = readStringList("recommendedToolKeywords")
            )
        } finally {
            bitmaps.forEach { it.recycle() }
        }
    }

    suspend fun streamPdfChat(
        pdfFile: File?,
        history: List<AiChatMessage>,
        userQuestion: String,
        onPartialText: (String) -> Unit
    ): String {
        val bitmaps = if (pdfFile != null && pdfFile.exists()) {
            renderCompactPagesForAi(pdfFile, maxPages = 4)
        } else emptyList()

        try {
            val chatHistory = history.map { msg ->
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            }
            val userContent = content("user") {
                bitmaps.forEach { image(it) }
                text(userQuestion)
            }

            return runWithFallback(
                primary = primaryGeneralModel,
                fallback = fallbackGeneralModel
            ) { model ->
                val chat = model.startChat(history = chatHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onPartialText(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } finally {
            bitmaps.forEach { it.recycle() }
        }
    }

    suspend fun streamTranslatePdf(
        pdfFile: File,
        targetLanguage: String,
        onPartialText: (String) -> Unit
    ): String {
        val bitmaps = renderCompactPagesForAi(pdfFile, maxPages = 4)
        try {
            val prompt = content {
                bitmaps.forEach { image(it) }
                text(
                    "Read all visible text across these PDF pages and produce a clean, accurate, well-structured " +
                        "translation into $targetLanguage. Preserve headings and bullet structure cleanly so it can be exported directly to PDF."
                )
            }

            return runWithFallback(
                primary = primaryGeneralModel,
                fallback = fallbackGeneralModel
            ) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onPartialText(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } finally {
            bitmaps.forEach { it.recycle() }
        }
    }

    suspend fun streamDraftDocument(
        topic: String,
        style: String,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = "Draft a polished, print-ready $style document about the following request. " +
            "Use clear # headings and concise paragraphs or bullet points suitable for exporting straight to a PDF:\n\n$topic"

        return runWithFallback(
            primary = primaryGeneralModel,
            fallback = fallbackGeneralModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamYouTubeStudyNotes(
        videoTitle: String,
        channelName: String,
        videoUrl: String,
        outputLanguage: String,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            Create clean, structured, print-ready study notes and an executive guide in $outputLanguage for this YouTube video:
            Title: $videoTitle
            Channel: $channelName
            Link: $videoUrl

            Format clearly using # headings and bullet points (no markdown tables):
            # Overview
            # Key Concepts & Takeaways
            # Step-by-Step Study / Action Checklist
            # Important Terms to Remember
        """.trimIndent()

        return runWithFallback(
            primary = primaryGeneralModel,
            fallback = fallbackGeneralModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private suspend fun renderCompactPagesForAi(file: File, maxPages: Int): List<Bitmap> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<Bitmap>()
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = min(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val targetMax = 920f
                            val scale = min(targetMax / max(1, page.width), targetMax / max(1, page.height))
                                .coerceIn(0.5f, 1.4f)
                            val w = max(1, (page.width * scale).toInt())
                            val h = max(1, (page.height * scale).toInt())
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            result.add(bmp)
                        }
                    }
                }
            }
            result
        }
}
