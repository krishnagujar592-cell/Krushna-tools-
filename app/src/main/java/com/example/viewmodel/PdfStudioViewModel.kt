package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.ToolCatalog
import com.example.engine.PdfGraphicsHelpers
import com.example.engine.PdfToolEngine
import com.example.model.AppLanguage
import com.example.model.AppearanceConfig
import com.example.model.CornerStyle
import com.example.model.GlassStyle
import com.example.model.PdfTool
import com.example.model.StudioThemePreset
import com.example.model.TextSizeScale
import com.example.model.ThemeMode
import com.example.model.ToolCategory
import com.example.model.ToolExecutionResult
import com.example.model.ToolInputKind
import com.example.model.WorkspaceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AttachedInputFile(
    val displayName: String,
    val localFile: File,
    val pageCount: Int,
    val sizeBytes: Long
)

sealed interface ToolRunState {
    data object Idle : ToolRunState
    data class Running(val message: String) : ToolRunState
    data class Success(val result: ToolExecutionResult) : ToolRunState
    data class Error(val message: String) : ToolRunState
}

data class ActiveToolWorkspace(
    val tool: PdfTool,
    val pdfInputs: List<AttachedInputFile> = emptyList(),
    val imageUris: List<Uri> = emptyList(),
    val param1: String = tool.defaultParam1,
    val param2: String = tool.defaultParam2,
    val runState: ToolRunState = ToolRunState.Idle
)

class PdfStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ToolCategory?>(null)
    val selectedCategory: StateFlow<ToolCategory?> = _selectedCategory.asStateFlow()

    private val _workspaceFiles = MutableStateFlow<List<WorkspaceFile>>(emptyList())
    val workspaceFiles: StateFlow<List<WorkspaceFile>> = _workspaceFiles.asStateFlow()

    private val _activeWorkspace = MutableStateFlow<ActiveToolWorkspace?>(null)
    val activeWorkspace: StateFlow<ActiveToolWorkspace?> = _activeWorkspace.asStateFlow()

    val favoriteToolIds: StateFlow<Set<String>> = prefs.favoriteToolIds.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )

    val recentTools: StateFlow<List<PdfTool>> = prefs.recentToolIds.combine(MutableStateFlow(Unit)) { ids, _ ->
        ids.mapNotNull { ToolCatalog.findById(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM
    )

    val themePreset: StateFlow<StudioThemePreset> = prefs.themePreset.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), StudioThemePreset.MOCHA_SLATE_LIQUID
    )

    val appearanceConfig: StateFlow<AppearanceConfig> = prefs.appearanceConfig.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppearanceConfig()
    )

    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH
    )

    val filteredTools: StateFlow<List<PdfTool>> = combine(
        _searchQuery,
        _selectedCategory
    ) { query, category ->
        ToolCatalog.search(query, category)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ToolCatalog.allTools)

    init {
        refreshWorkspaceFiles()
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ToolCategory?) {
        _selectedCategory.value = category
    }

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch { prefs.toggleFavorite(toolId) }
    }

    fun cycleTheme() {
        viewModelScope.launch { prefs.cycleThemeMode() }
    }

    fun selectThemePreset(preset: StudioThemePreset) {
        viewModelScope.launch { prefs.setThemePreset(preset) }
    }

    fun setGlassStyle(style: GlassStyle) {
        viewModelScope.launch { prefs.setGlassStyle(style) }
    }

    fun setCornerStyle(style: CornerStyle) {
        viewModelScope.launch { prefs.setCornerStyle(style) }
    }

    fun setTextSizeScale(scale: TextSizeScale) {
        viewModelScope.launch { prefs.setTextSizeScale(scale) }
    }

    fun setShowDynamicIsland(enabled: Boolean) {
        viewModelScope.launch { prefs.setShowDynamicIsland(enabled) }
    }

    fun setAmbientAuraEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAmbientAuraEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    }

    fun resetAppearance() {
        viewModelScope.launch { prefs.resetAppearanceDefaults() }
    }

    fun toggleLanguage() {
        viewModelScope.launch { prefs.toggleLanguage() }
    }

    fun refreshWorkspaceFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            _workspaceFiles.value = PdfToolEngine.listWorkspaceFiles(getApplication())
        }
    }

    fun deleteWorkspaceFile(file: WorkspaceFile) {
        viewModelScope.launch(Dispatchers.IO) {
            PdfToolEngine.deleteWorkspaceFile(File(file.filePath))
            _workspaceFiles.value = PdfToolEngine.listWorkspaceFiles(getApplication())
        }
    }

    fun openTool(toolId: String) {
        val tool = ToolCatalog.findById(toolId) ?: return
        _activeWorkspace.value = ActiveToolWorkspace(tool = tool)
    }

    fun updateParam1(value: String) {
        _activeWorkspace.value = _activeWorkspace.value?.copy(param1 = value, runState = ToolRunState.Idle)
    }

    fun updateParam2(value: String) {
        _activeWorkspace.value = _activeWorkspace.value?.copy(param2 = value, runState = ToolRunState.Idle)
    }

    fun attachPdfUris(uris: List<Uri>, append: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val attached = uris.mapNotNull { uri ->
                runCatching {
                    val file = PdfGraphicsHelpers.copyUriToTempFile(ctx, uri)
                    val displayName = resolveDisplayName(uri) ?: file.name
                    val pages = PdfGraphicsHelpers.getPdfPageCount(file)
                    AttachedInputFile(displayName, file, pages, file.length())
                }.getOrNull()
            }
            val current = _activeWorkspace.value ?: return@launch
            val merged = if (append) current.pdfInputs + attached else attached
            _activeWorkspace.value = current.copy(pdfInputs = merged, runState = ToolRunState.Idle)
        }
    }

    fun attachSamplePdf(append: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val current = _activeWorkspace.value ?: return@launch
            val variant = if (current.pdfInputs.isEmpty() || !append) 1 else 2
            val sample = PdfGraphicsHelpers.createDemoSamplePdf(ctx, variant)
            val attached = AttachedInputFile(
                displayName = if (variant == 1) "Krushna_Studio_Sample_A.pdf" else "Partner_Brief_Sample_B.pdf",
                localFile = sample,
                pageCount = PdfGraphicsHelpers.getPdfPageCount(sample),
                sizeBytes = sample.length()
            )
            val nextList = if (append || current.tool.inputKind in setOf(ToolInputKind.MULTI_PDF, ToolInputKind.DUAL_PDF)) {
                current.pdfInputs + attached
            } else {
                listOf(attached)
            }
            _activeWorkspace.value = current.copy(pdfInputs = nextList, runState = ToolRunState.Idle)
        }
    }

    fun removeInputPdfAt(index: Int) {
        val current = _activeWorkspace.value ?: return
        val updated = current.pdfInputs.toMutableList().also {
            if (index in it.indices) it.removeAt(index)
        }
        _activeWorkspace.value = current.copy(pdfInputs = updated, runState = ToolRunState.Idle)
    }

    fun attachImages(uris: List<Uri>) {
        val current = _activeWorkspace.value ?: return
        _activeWorkspace.value = current.copy(imageUris = uris, runState = ToolRunState.Idle)
    }

    fun runActiveTool(onToolSuccess: ((ToolExecutionResult, String) -> Unit)? = null) {
        val ws = _activeWorkspace.value ?: return
        val needsPdf = ws.tool.inputKind in setOf(ToolInputKind.SINGLE_PDF, ToolInputKind.MULTI_PDF, ToolInputKind.DUAL_PDF)

        viewModelScope.launch {
            _activeWorkspace.value = ws.copy(runState = ToolRunState.Running("Running ${ws.tool.name}…"))
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val ctx = getApplication<Application>()
                    val preparedPdfs = when {
                        !needsPdf -> emptyList()
                        ws.pdfInputs.isEmpty() -> {
                            // Auto-seed sample PDF(s) if user taps Run directly without picking
                            if (ws.tool.inputKind in setOf(ToolInputKind.MULTI_PDF, ToolInputKind.DUAL_PDF)) {
                                listOf(
                                    PdfGraphicsHelpers.createDemoSamplePdf(ctx, 1),
                                    PdfGraphicsHelpers.createDemoSamplePdf(ctx, 2)
                                )
                            } else {
                                listOf(PdfGraphicsHelpers.createDemoSamplePdf(ctx, 1))
                            }
                        }
                        ws.tool.inputKind in setOf(ToolInputKind.MULTI_PDF, ToolInputKind.DUAL_PDF) && ws.pdfInputs.size == 1 -> {
                            listOf(ws.pdfInputs.first().localFile, PdfGraphicsHelpers.createDemoSamplePdf(ctx, 2))
                        }
                        else -> ws.pdfInputs.map { it.localFile }
                    }
                    PdfToolEngine.executeTool(
                        context = ctx,
                        tool = ws.tool,
                        pdfFiles = preparedPdfs,
                        imageUris = ws.imageUris,
                        param1 = ws.param1,
                        param2 = ws.param2
                    )
                }
            }

            result.onSuccess { execResult ->
                prefs.recordRecentTool(ws.tool.id)
                refreshWorkspaceFiles()
                _activeWorkspace.value = _activeWorkspace.value?.copy(
                    runState = ToolRunState.Success(execResult)
                )
                onToolSuccess?.invoke(execResult, ws.tool.name)
            }.onFailure { err ->
                _activeWorkspace.value = _activeWorkspace.value?.copy(
                    runState = ToolRunState.Error(err.localizedMessage ?: "Failed to process document")
                )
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
