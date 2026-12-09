package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.PdfGraphicsHelpers
import com.example.engine.PdfTextEditorEngine
import com.example.model.EditorFontFamily
import com.example.model.EditorStampPreset
import com.example.model.EditorToolMode
import com.example.model.NormalizedPoint
import com.example.model.PdfEditorSnapshot
import com.example.model.PdfHighlightAnnotation
import com.example.model.PdfInkStroke
import com.example.model.PdfStampAnnotation
import com.example.model.PdfTextAnnotation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SelectedElementType { TEXT, HIGHLIGHT, STAMP }

data class PdfTextEditorUiState(
    val sourceFile: File? = null,
    val documentTitle: String = "",
    val sourcePageCount: Int = 0,
    val currentPage: Int = 0,
    val currentPageBitmap: Bitmap? = null,
    val pageAspectRatio: Float = 595f / 842f,
    val isLoadingPage: Boolean = false,
    val activeMode: EditorToolMode = EditorToolMode.TEXT,
    val snapshot: PdfEditorSnapshot = PdfEditorSnapshot(),
    val selectedElementId: String? = null,
    val selectedElementType: SelectedElementType? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val penColorHex: Long = 0xFF14171FL,
    val penWidthPt: Float = 3.2f,
    val highlightColorHex: Long = 0xFFFFEB3BL,
    val isExporting: Boolean = false,
    val exportedFile: File? = null,
    val statusMessage: String? = null
) {
    val totalPageCount: Int
        get() = (sourcePageCount + snapshot.extraBlankPages).coerceAtLeast(if (sourceFile != null) 1 else 0)

    val selectedText: PdfTextAnnotation?
        get() = if (selectedElementType == SelectedElementType.TEXT) {
            snapshot.texts.firstOrNull { it.id == selectedElementId }
        } else null

    val selectedHighlight: PdfHighlightAnnotation?
        get() = if (selectedElementType == SelectedElementType.HIGHLIGHT) {
            snapshot.highlights.firstOrNull { it.id == selectedElementId }
        } else null

    val selectedStamp: PdfStampAnnotation?
        get() = if (selectedElementType == SelectedElementType.STAMP) {
            snapshot.stamps.firstOrNull { it.id == selectedElementId }
        } else null
}

class PdfTextEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PdfTextEditorUiState())
    val uiState: StateFlow<PdfTextEditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<PdfEditorSnapshot>()
    private val redoStack = ArrayDeque<PdfEditorSnapshot>()
    private val maxHistory = 40

    fun openPdfFile(file: File, displayTitle: String? = null) {
        if (!file.exists()) {
            _uiState.update { it.copy(statusMessage = "Selected PDF file was not found.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPage = true, statusMessage = null, exportedFile = null) }
            val pageCount = withContext(Dispatchers.IO) {
                PdfGraphicsHelpers.getPdfPageCount(file).coerceAtLeast(1)
            }
            undoStack.clear()
            redoStack.clear()
            _uiState.value = PdfTextEditorUiState(
                sourceFile = file,
                documentTitle = displayTitle ?: file.nameWithoutExtension,
                sourcePageCount = pageCount,
                currentPage = 0,
                isLoadingPage = true,
                activeMode = EditorToolMode.TEXT
            )
            renderPage(file, pageIndex = 0, sourcePageCount = pageCount)
        }
    }

    fun openPdfUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPage = true, statusMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = resolveDisplayName(uri)
                    val copied = PdfGraphicsHelpers.copyUriToTempFile(getApplication(), uri, "edit_src")
                    copied to name
                }
            }
            result.onSuccess { (file, name) ->
                openPdfFile(file, displayTitle = name.removeSuffix(".pdf"))
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingPage = false,
                        statusMessage = err.message ?: "Could not load selected PDF."
                    )
                }
            }
        }
    }

    fun openBlankA4Document() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPage = true, statusMessage = null) }
            val file = withContext(Dispatchers.IO) {
                PdfTextEditorEngine.createBlankA4Pdf(getApplication(), "Blank_Doc")
            }
            openPdfFile(file, displayTitle = "New Document")
            // Pre-place an inviting editable title box on the blank page
            addTextAnnotation(
                xNorm = 0.08f,
                yNorm = 0.08f,
                initialText = "Document Title",
                fontSizeSp = 22f,
                bold = true,
                withWhiteoutCover = false
            )
        }
    }

    fun openSampleDocument() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPage = true, statusMessage = null) }
            val file = withContext(Dispatchers.IO) {
                PdfGraphicsHelpers.createDemoSamplePdf(getApplication(), variant = 1)
            }
            openPdfFile(file, displayTitle = "Krushna Sample PDF")
        }
    }

    fun closeDocument() {
        undoStack.clear()
        redoStack.clear()
        _uiState.value = PdfTextEditorUiState()
    }

    fun setMode(mode: EditorToolMode) {
        _uiState.update {
            it.copy(
                activeMode = mode,
                selectedElementId = if (mode == EditorToolMode.DRAW) null else it.selectedElementId,
                selectedElementType = if (mode == EditorToolMode.DRAW) null else it.selectedElementType
            )
        }
    }

    fun goToPage(pageIndex: Int) {
        val state = _uiState.value
        val src = state.sourceFile ?: return
        val clamped = pageIndex.coerceIn(0, (state.totalPageCount - 1).coerceAtLeast(0))
        if (clamped == state.currentPage && state.currentPageBitmap != null) return
        _uiState.update {
            it.copy(
                currentPage = clamped,
                selectedElementId = null,
                selectedElementType = null,
                isLoadingPage = true
            )
        }
        viewModelScope.launch {
            renderPage(src, clamped, state.sourcePageCount)
        }
    }

    fun addBlankPage() {
        val state = _uiState.value
        val src = state.sourceFile ?: return
        commitSnapshot(state.snapshot.copy(extraBlankPages = state.snapshot.extraBlankPages + 1))
        val newPageIdx = state.sourcePageCount + state.snapshot.extraBlankPages
        _uiState.update {
            it.copy(
                currentPage = newPageIdx,
                selectedElementId = null,
                selectedElementType = null,
                isLoadingPage = true,
                statusMessage = "Blank A4 page added (Page ${newPageIdx + 1})"
            )
        }
        viewModelScope.launch {
            renderPage(src, newPageIdx, state.sourcePageCount)
        }
    }

    fun selectElement(id: String?, type: SelectedElementType?) {
        _uiState.update {
            it.copy(selectedElementId = id, selectedElementType = type)
        }
    }

    fun addTextAnnotation(
        xNorm: Float,
        yNorm: Float,
        initialText: String = "Tap to edit text",
        fontSizeSp: Float = 16f,
        bold: Boolean = false,
        withWhiteoutCover: Boolean = false
    ) {
        val state = _uiState.value
        val item = PdfTextAnnotation(
            pageIndex = state.currentPage,
            xNorm = xNorm.coerceIn(0.03f, 0.72f),
            yNorm = yNorm.coerceIn(0.03f, 0.88f),
            widthNorm = if (withWhiteoutCover) 0.44f else 0.48f,
            text = initialText,
            fontSizeSp = fontSizeSp,
            colorHex = 0xFF14171FL,
            backgroundColorHex = if (withWhiteoutCover) 0xFFFFFFFFL else null,
            bold = bold
        )
        commitSnapshot(state.snapshot.copy(texts = state.snapshot.texts + item))
        _uiState.update {
            it.copy(
                selectedElementId = item.id,
                selectedElementType = SelectedElementType.TEXT,
                activeMode = EditorToolMode.SELECT
            )
        }
    }

    fun updateSelectedText(transform: (PdfTextAnnotation) -> PdfTextAnnotation) {
        val state = _uiState.value
        val id = state.selectedElementId ?: return
        if (state.selectedElementType != SelectedElementType.TEXT) return
        val updated = state.snapshot.texts.map { if (it.id == id) transform(it) else it }
        // Direct state update during typing/slider drags without flooding undo stack on every keystroke
        _uiState.update { it.copy(snapshot = it.snapshot.copy(texts = updated)) }
    }

    fun updateSelectedTextCommitted(transform: (PdfTextAnnotation) -> PdfTextAnnotation) {
        val state = _uiState.value
        val id = state.selectedElementId ?: return
        if (state.selectedElementType != SelectedElementType.TEXT) return
        val updated = state.snapshot.texts.map { if (it.id == id) transform(it) else it }
        commitSnapshot(state.snapshot.copy(texts = updated))
    }

    fun moveTextAnnotation(id: String, dxNorm: Float, dyNorm: Float) {
        _uiState.update { state ->
            val updated = state.snapshot.texts.map { item ->
                if (item.id == id) {
                    item.copy(
                        xNorm = (item.xNorm + dxNorm).coerceIn(0.01f, 0.90f),
                        yNorm = (item.yNorm + dyNorm).coerceIn(0.01f, 0.94f)
                    )
                } else item
            }
            state.copy(snapshot = state.snapshot.copy(texts = updated))
        }
    }

    fun addHighlightAnnotation(xNorm: Float, yNorm: Float) {
        val state = _uiState.value
        val item = PdfHighlightAnnotation(
            pageIndex = state.currentPage,
            xNorm = xNorm.coerceIn(0.03f, 0.65f),
            yNorm = yNorm.coerceIn(0.03f, 0.92f),
            widthNorm = 0.48f,
            heightNorm = 0.038f,
            colorHex = state.highlightColorHex
        )
        commitSnapshot(state.snapshot.copy(highlights = state.snapshot.highlights + item))
        _uiState.update {
            it.copy(
                selectedElementId = item.id,
                selectedElementType = SelectedElementType.HIGHLIGHT,
                activeMode = EditorToolMode.SELECT
            )
        }
    }

    fun updateSelectedHighlight(transform: (PdfHighlightAnnotation) -> PdfHighlightAnnotation) {
        val state = _uiState.value
        val id = state.selectedElementId ?: return
        if (state.selectedElementType != SelectedElementType.HIGHLIGHT) return
        val updated = state.snapshot.highlights.map { if (it.id == id) transform(it) else it }
        _uiState.update { it.copy(snapshot = it.snapshot.copy(highlights = updated)) }
    }

    fun moveHighlightAnnotation(id: String, dxNorm: Float, dyNorm: Float) {
        _uiState.update { state ->
            val updated = state.snapshot.highlights.map { item ->
                if (item.id == id) {
                    item.copy(
                        xNorm = (item.xNorm + dxNorm).coerceIn(0.01f, 0.92f),
                        yNorm = (item.yNorm + dyNorm).coerceIn(0.01f, 0.95f)
                    )
                } else item
            }
            state.copy(snapshot = state.snapshot.copy(highlights = updated))
        }
    }

    fun addStampAnnotation(
        preset: EditorStampPreset,
        includeDate: Boolean = true,
        xNorm: Float = 0.50f,
        yNorm: Float = 0.45f
    ) {
        val state = _uiState.value
        val today = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        val stamp = PdfStampAnnotation(
            pageIndex = state.currentPage,
            xNorm = xNorm.coerceIn(0.14f, 0.86f),
            yNorm = yNorm.coerceIn(0.08f, 0.90f),
            text = preset.label,
            subText = if (includeDate) today else "",
            colorHex = preset.colorHex
        )
        commitSnapshot(state.snapshot.copy(stamps = state.snapshot.stamps + stamp))
        _uiState.update {
            it.copy(
                selectedElementId = stamp.id,
                selectedElementType = SelectedElementType.STAMP,
                activeMode = EditorToolMode.SELECT
            )
        }
    }

    fun updateSelectedStamp(transform: (PdfStampAnnotation) -> PdfStampAnnotation) {
        val state = _uiState.value
        val id = state.selectedElementId ?: return
        if (state.selectedElementType != SelectedElementType.STAMP) return
        val updated = state.snapshot.stamps.map { if (it.id == id) transform(it) else it }
        _uiState.update { it.copy(snapshot = it.snapshot.copy(stamps = updated)) }
    }

    fun moveStampAnnotation(id: String, dxNorm: Float, dyNorm: Float) {
        _uiState.update { state ->
            val updated = state.snapshot.stamps.map { item ->
                if (item.id == id) {
                    item.copy(
                        xNorm = (item.xNorm + dxNorm).coerceIn(0.10f, 0.90f),
                        yNorm = (item.yNorm + dyNorm).coerceIn(0.06f, 0.94f)
                    )
                } else item
            }
            state.copy(snapshot = state.snapshot.copy(stamps = updated))
        }
    }

    fun addInkStroke(points: List<NormalizedPoint>) {
        if (points.isEmpty()) return
        val state = _uiState.value
        val stroke = PdfInkStroke(
            pageIndex = state.currentPage,
            points = points,
            colorHex = state.penColorHex,
            strokeWidthPt = state.penWidthPt
        )
        commitSnapshot(state.snapshot.copy(strokes = state.snapshot.strokes + stroke))
    }

    fun setPenColor(hex: Long) {
        _uiState.update { it.copy(penColorHex = hex) }
    }

    fun setPenWidth(widthPt: Float) {
        _uiState.update { it.copy(penWidthPt = widthPt.coerceIn(1.5f, 10f)) }
    }

    fun setHighlightColor(hex: Long) {
        _uiState.update { it.copy(highlightColorHex = hex) }
        updateSelectedHighlight { it.copy(colorHex = hex) }
    }

    fun deleteSelectedElement() {
        val state = _uiState.value
        val id = state.selectedElementId ?: return
        val next = when (state.selectedElementType) {
            SelectedElementType.TEXT -> state.snapshot.copy(texts = state.snapshot.texts.filterNot { it.id == id })
            SelectedElementType.HIGHLIGHT -> state.snapshot.copy(highlights = state.snapshot.highlights.filterNot { it.id == id })
            SelectedElementType.STAMP -> state.snapshot.copy(stamps = state.snapshot.stamps.filterNot { it.id == id })
            null -> return
        }
        commitSnapshot(next)
        _uiState.update { it.copy(selectedElementId = null, selectedElementType = null) }
    }

    fun clearCurrentPageEdits() {
        val state = _uiState.value
        val p = state.currentPage
        val next = state.snapshot.copy(
            texts = state.snapshot.texts.filterNot { it.pageIndex == p },
            highlights = state.snapshot.highlights.filterNot { it.pageIndex == p },
            stamps = state.snapshot.stamps.filterNot { it.pageIndex == p },
            strokes = state.snapshot.strokes.filterNot { it.pageIndex == p }
        )
        commitSnapshot(next)
        _uiState.update {
            it.copy(
                selectedElementId = null,
                selectedElementType = null,
                statusMessage = "Cleared edits on Page ${p + 1}"
            )
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.snapshot
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(
                snapshot = prev,
                selectedElementId = null,
                selectedElementType = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.snapshot
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _uiState.update {
            it.copy(
                snapshot = next,
                selectedElementId = null,
                selectedElementType = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun exportEditedPdf(
        onSaved: (file: File, pageCount: Int, summary: String) -> Unit
    ) {
        val state = _uiState.value
        val src = state.sourceFile ?: return
        if (state.isExporting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, statusMessage = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val baseName = "${state.documentTitle.ifBlank { "Krushna_Doc" }}_Edited"
                    val out = PdfTextEditorEngine.exportEditedPdf(
                        context = getApplication(),
                        sourceFile = src,
                        snapshot = state.snapshot,
                        outputBaseName = baseName
                    )
                    val pages = PdfGraphicsHelpers.getPdfPageCount(out).coerceAtLeast(1)
                    out to pages
                }
            }

            result.onSuccess { (file, pages) ->
                val editsSummary = buildString {
                    append("${state.snapshot.texts.size} text")
                    if (state.snapshot.highlights.isNotEmpty()) append(", ${state.snapshot.highlights.size} highlight")
                    if (state.snapshot.stamps.isNotEmpty()) append(", ${state.snapshot.stamps.size} stamp")
                    if (state.snapshot.strokes.isNotEmpty()) append(", ${state.snapshot.strokes.size} ink")
                    append(" • $pages pg")
                }
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportedFile = file,
                        statusMessage = "Saved to your login vault: ${file.name}"
                    )
                }
                onSaved(file, pages, editsSummary)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        statusMessage = err.message ?: "Failed to export edited PDF."
                    )
                }
            }
        }
    }

    private fun commitSnapshot(next: PdfEditorSnapshot) {
        val current = _uiState.value.snapshot
        undoStack.addLast(current)
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update {
            it.copy(
                snapshot = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    private suspend fun renderPage(file: File, pageIndex: Int, sourcePageCount: Int) {
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                if (pageIndex < sourcePageCount) {
                    val bmp = PdfGraphicsHelpers.renderSinglePage(file, pageIndex, 1.8f)
                    val ratio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.45f, 1.8f)
                    bmp to ratio
                } else {
                    val blank = Bitmap.createBitmap(1070, 1515, Bitmap.Config.ARGB_8888)
                    Canvas(blank).drawColor(Color.WHITE)
                    blank to (595f / 842f)
                }
            }.getOrNull()
        }
        _uiState.update {
            it.copy(
                currentPageBitmap = rendered?.first,
                pageAspectRatio = rendered?.second ?: (595f / 842f),
                isLoadingPage = false
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        val cr = getApplication<Application>().contentResolver
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx) ?: "Document.pdf"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Document.pdf"
    }
}
