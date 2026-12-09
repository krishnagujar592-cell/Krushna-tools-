package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.GeminiPdfRepository
import com.example.ai.PdfAiAnalysis
import com.example.engine.PdfGraphicsHelpers
import com.example.engine.PdfTemplateGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "GeminiAiViewModel"

enum class AiStudioMode(val label: String) {
    ANALYZE("AI Scan"),
    CHAT("Ask Assistant"),
    WRITER("Draft PDF"),
    TRANSLATE("Translate")
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Loading : AnalysisUiState
    data class Success(val analysis: PdfAiAnalysis) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

sealed interface StreamUiState {
    data object Idle : StreamUiState
    data object Loading : StreamUiState
    data class Streaming(val text: String) : StreamUiState
    data class Success(val text: String) : StreamUiState
    data class Error(val message: String) : StreamUiState
}

class GeminiAiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GeminiPdfRepository()

    private val _mode = MutableStateFlow(AiStudioMode.ANALYZE)
    val mode: StateFlow<AiStudioMode> = _mode.asStateFlow()

    private val _selectedPdf = MutableStateFlow<AttachedInputFile?>(null)
    val selectedPdf: StateFlow<AttachedInputFile?> = _selectedPdf.asStateFlow()

    private val _scanOutputLanguage = MutableStateFlow("English")
    val scanOutputLanguage: StateFlow<String> = _scanOutputLanguage.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatStreamState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val chatStreamState: StateFlow<StreamUiState> = _chatStreamState.asStateFlow()

    private val _writerState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val writerState: StateFlow<StreamUiState> = _writerState.asStateFlow()

    private val _translateState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val translateState: StateFlow<StreamUiState> = _translateState.asStateFlow()

    private val _exportedPdf = MutableStateFlow<File?>(null)
    val exportedPdf: StateFlow<File?> = _exportedPdf.asStateFlow()

    fun selectMode(mode: AiStudioMode) {
        _mode.value = mode
        _exportedPdf.value = null
    }

    fun setScanOutputLanguage(language: String) {
        _scanOutputLanguage.value = language
    }

    fun attachPdfUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val ctx = getApplication<Application>()
                val local = PdfGraphicsHelpers.copyUriToTempFile(ctx, uri, "ai_src")
                val name = resolveDisplayName(uri) ?: local.name
                val pages = PdfGraphicsHelpers.getPdfPageCount(local)
                AttachedInputFile(name, local, pages, local.length())
            }.onSuccess { attached ->
                _selectedPdf.value = attached
                _analysisState.value = AnalysisUiState.Idle
                _translateState.value = StreamUiState.Idle
                _exportedPdf.value = null
            }
        }
    }

    /**
     * Loads any existing PDF from Output Vault or Tool Workspace directly into AI PDF Scanner and auto-runs scan.
     */
    fun openPdfInAiScanner(file: File, autoScan: Boolean = true) {
        if (!file.exists()) return
        _mode.value = AiStudioMode.ANALYZE
        _exportedPdf.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val pages = PdfGraphicsHelpers.getPdfPageCount(file)
            _selectedPdf.value = AttachedInputFile(
                displayName = file.name,
                localFile = file,
                pageCount = pages,
                sizeBytes = file.length()
            )
            if (autoScan) {
                runStructuredAnalysis()
            }
        }
    }

    fun attachSamplePdf() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val sample = PdfGraphicsHelpers.createDemoSamplePdf(ctx, 1)
            _selectedPdf.value = AttachedInputFile(
                displayName = "Krushna_Studio_Sample.pdf",
                localFile = sample,
                pageCount = PdfGraphicsHelpers.getPdfPageCount(sample),
                sizeBytes = sample.length()
            )
            _analysisState.value = AnalysisUiState.Idle
            _translateState.value = StreamUiState.Idle
            _exportedPdf.value = null
        }
    }

    private suspend fun ensurePdfFile(): File {
        _selectedPdf.value?.localFile?.takeIf { it.exists() }?.let { return it }
        return withContext(Dispatchers.IO) {
            val sample = PdfGraphicsHelpers.createDemoSamplePdf(getApplication(), 1)
            _selectedPdf.value = AttachedInputFile(
                displayName = "Krushna_Studio_Sample.pdf",
                localFile = sample,
                pageCount = PdfGraphicsHelpers.getPdfPageCount(sample),
                sizeBytes = sample.length()
            )
            sample
        }
    }

    fun runStructuredAnalysis() {
        viewModelScope.launch {
            _analysisState.value = AnalysisUiState.Loading
            _exportedPdf.value = null
            try {
                val pdfFile = ensurePdfFile()
                val result = repository.analyzePdfStructured(pdfFile, _scanOutputLanguage.value)
                _analysisState.value = AnalysisUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI PDF scan timed out", e)
                _analysisState.value = AnalysisUiState.Error("PDF scan timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI PDF scan failed", e)
                _analysisState.value = AnalysisUiState.Error(e.localizedMessage ?: "AI PDF scan failed.")
            }
        }
    }

    fun exportScanReportToPdf(analysis: PdfAiAnalysis, onExported: (File) -> Unit) {
        val body = buildString {
            appendLine("# ${analysis.documentTitle}")
            appendLine("Type: ${analysis.documentType} | Language: ${analysis.languageDetected} | Pages Scanned: ${analysis.pagesScanned}")
            appendLine()
            appendLine("# Executive Summary")
            appendLine(analysis.executiveSummary)
            if (analysis.extractedFields.isNotEmpty()) {
                appendLine()
                appendLine("# Extracted Key Details")
                analysis.extractedFields.forEach { f ->
                    appendLine("- ${f.label}: ${f.value}")
                }
            }
            if (analysis.pageByPageBreakdown.isNotEmpty()) {
                appendLine()
                appendLine("# Page-by-Page Breakdown")
                analysis.pageByPageBreakdown.forEach { p ->
                    appendLine("Page ${p.pageNumber} - ${p.heading}: ${p.details}")
                }
            }
            if (analysis.keyPoints.isNotEmpty()) {
                appendLine()
                appendLine("# Key Takeaways")
                analysis.keyPoints.forEach { appendLine("- $it") }
            }
            if (analysis.warningsOrDeadlines.isNotEmpty()) {
                appendLine()
                appendLine("# Alerts & Deadlines")
                analysis.warningsOrDeadlines.forEach { appendLine("- $it") }
            }
            if (analysis.actionItems.isNotEmpty()) {
                appendLine()
                appendLine("# Suggested Next Steps")
                analysis.actionItems.forEach { appendLine("- $it") }
            }
        }
        exportTextToPdf("AI Scan Report - ${analysis.documentTitle}", body, onExported)
    }

    fun sendChatMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val historySnapshot = _chatMessages.value
        _chatMessages.value = historySnapshot + AiChatMessage(isUser = true, text = trimmed)

        viewModelScope.launch {
            _chatStreamState.value = StreamUiState.Loading
            try {
                val pdfFile = _selectedPdf.value?.localFile?.takeIf { it.exists() }
                val reply = repository.streamPdfChat(
                    pdfFile = pdfFile,
                    history = historySnapshot,
                    userQuestion = trimmed,
                    onPartialText = { partial ->
                        _chatStreamState.value = StreamUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = false, text = reply)
                    _chatStreamState.value = StreamUiState.Success(reply)
                } else {
                    _chatStreamState.value = StreamUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PDF chat timed out", e)
                _chatStreamState.value = StreamUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF chat failed", e)
                _chatStreamState.value = StreamUiState.Error(e.localizedMessage ?: "Chat request failed.")
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        _chatStreamState.value = StreamUiState.Idle
    }

    fun generateDocumentDraft(topic: String, style: String) {
        val trimmed = topic.trim()
        if (trimmed.isEmpty()) return
        _exportedPdf.value = null
        viewModelScope.launch {
            _writerState.value = StreamUiState.Loading
            try {
                val full = repository.streamDraftDocument(
                    topic = trimmed,
                    style = style,
                    onPartialText = { partial ->
                        _writerState.value = StreamUiState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    _writerState.value = StreamUiState.Success(full)
                } else {
                    _writerState.value = StreamUiState.Error("Model returned an empty draft.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft generation timed out", e)
                _writerState.value = StreamUiState.Error("Draft generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft generation failed", e)
                _writerState.value = StreamUiState.Error(e.localizedMessage ?: "Draft generation failed.")
            }
        }
    }

    fun translateAttachedPdf(targetLanguage: String) {
        _exportedPdf.value = null
        viewModelScope.launch {
            _translateState.value = StreamUiState.Loading
            try {
                val pdfFile = ensurePdfFile()
                val full = repository.streamTranslatePdf(
                    pdfFile = pdfFile,
                    targetLanguage = targetLanguage,
                    onPartialText = { partial ->
                        _translateState.value = StreamUiState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    _translateState.value = StreamUiState.Success(full)
                } else {
                    _translateState.value = StreamUiState.Error("Model returned an empty translation.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PDF translation timed out", e)
                _translateState.value = StreamUiState.Error("Translation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF translation failed", e)
                _translateState.value = StreamUiState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun exportTextToPdf(title: String, bodyText: String, onExported: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val (file, _) = PdfTemplateGenerator.generateFromTextOrTemplate(
                    context = getApplication(),
                    mode = "MARKDOWN",
                    titleInput = title,
                    bodyInput = bodyText
                )
                file
            }.onSuccess { pdf ->
                _exportedPdf.value = pdf
                withContext(Dispatchers.Main) { onExported(pdf) }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }
}
