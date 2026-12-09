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

data class PdfAiAnalysis(
    val documentTitle: String,
    val documentType: String,
    val executiveSummary: String,
    val keyPoints: List<String>,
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
            "You are the intelligent document assistant inside PDF Krushna Tools, an Android app with 200 PDF tools. " +
                "Respond clearly, accurately, and concisely. Match the user's language (English, Marathi, Hindi, etc.) when requested. " +
                "When analyzing PDF page images, cite concrete details visible on the pages."
        )
    }

    private val pdfAnalysisSchema: Schema = Schema.obj(
        properties = mapOf(
            "documentTitle" to Schema.string(description = "Inferred title of the PDF document"),
            "documentType" to Schema.string(description = "Category such as Report, Invoice, Contract, Resume, Study Notes, or Form"),
            "executiveSummary" to Schema.string(description = "Concise 2-3 sentence summary of the document"),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 crisp bullet takeaways from the document"
            ),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "Recommended follow-ups or next steps based on the content"
            ),
            "recommendedToolKeywords" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 short keywords matching useful PDF tools such as compress, watermark, dark mode, merge, split, rotate, a4, or signature"
            )
        ),
        optionalProperties = listOf("actionItems")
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

    private fun createAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = pdfAnalysisSchema
                maxOutputTokens = 4096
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

    private val primaryAnalysisModel by lazy {
        createAnalysisModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackAnalysisModel by lazy {
        createAnalysisModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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

    suspend fun analyzePdfStructured(pdfFile: File): PdfAiAnalysis {
        val bitmaps = renderCompactPagesForAi(pdfFile, maxPages = 4)
        try {
            val prompt = content {
                bitmaps.forEach { image(it) }
                text(
                    "Analyze the attached PDF page images carefully and return structured JSON describing " +
                        "the document title, type, executive summary, key takeaways, action items, and recommended PDF tools."
                )
            }

            val jsonString = runWithFallback(
                primary = primaryAnalysisModel,
                fallback = fallbackAnalysisModel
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
                throw IllegalStateException("Gemini returned an empty analysis response.")
            }

            val json = JSONObject(jsonString)
            val keyPointsArr = json.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (keyPointsArr != null) {
                    for (i in 0 until keyPointsArr.length()) {
                        add(keyPointsArr.getString(i))
                    }
                }
            }
            val actionsArr = json.optJSONArray("actionItems")
            val actionItems = buildList {
                if (actionsArr != null) {
                    for (i in 0 until actionsArr.length()) {
                        add(actionsArr.getString(i))
                    }
                }
            }
            val toolsArr = json.optJSONArray("recommendedToolKeywords")
            val tools = buildList {
                if (toolsArr != null) {
                    for (i in 0 until toolsArr.length()) {
                        add(toolsArr.getString(i))
                    }
                }
            }

            return PdfAiAnalysis(
                documentTitle = json.optString("documentTitle", pdfFile.nameWithoutExtension),
                documentType = json.optString("documentType", "PDF Document"),
                executiveSummary = json.optString("executiveSummary", ""),
                keyPoints = keyPoints,
                actionItems = actionItems,
                recommendedToolKeywords = tools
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
            renderCompactPagesForAi(pdfFile, maxPages = 3)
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

    private suspend fun renderCompactPagesForAi(file: File, maxPages: Int): List<Bitmap> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<Bitmap>()
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = min(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val targetMax = 960f
                            val scale = min(targetMax / max(1, page.width), targetMax / max(1, page.height))
                                .coerceIn(0.5f, 1.5f)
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
