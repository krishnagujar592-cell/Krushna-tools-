package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutCustomer
import com.example.data.CustomerPdfRepository
import com.example.engine.PdfGraphicsHelpers
import com.example.ui.components.AmbientGradientBackdrop
import com.example.ui.components.FloatingDockDestination
import com.example.ui.components.FloatingGlassBottomDock
import com.example.ui.components.QuickActionFab
import com.example.ui.components.QuickActionsBottomSheet
import com.example.ui.components.ThemeStudioBottomSheet
import com.example.ui.screens.ArcadeGamesScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CustomerAccountBottomSheet
import com.example.ui.screens.CustomerAuthScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FilesVaultScreen
import com.example.ui.screens.GeminiAiStudioScreen
import com.example.ui.screens.InAppSocialBrowserScreen
import com.example.ui.screens.MediaEditorStudioScreen
import com.example.ui.screens.PdfTextEditorScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.PhoneTransferScreen
import com.example.ui.screens.SocialMediaHubScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalStudioStrings
import com.example.ui.theme.PdfKrushnaTheme
import com.example.viewmodel.AiStudioMode
import com.example.viewmodel.ArcadeGamesViewModel
import com.example.viewmodel.CustomerVaultUiState
import com.example.viewmodel.CustomerVaultViewModel
import com.example.viewmodel.GeminiAiViewModel
import com.example.viewmodel.MediaEditorViewModel
import com.example.viewmodel.PdfStudioViewModel
import com.example.viewmodel.PdfTextEditorViewModel
import com.example.viewmodel.PhoneTransferViewModel
import com.example.viewmodel.SocialMediaHubViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_AI_STUDIO = "ai_studio"
private const val ROUTE_CATEGORIES = "categories"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_FILES = "files"
private const val ROUTE_TOOL = "tool/{toolId}"
private const val ROUTE_VIEWER = "viewer/{filePath}"
private const val ROUTE_TEXT_EDITOR = "text_editor"
private const val ROUTE_SOCIAL_HUB = "social_hub"
private const val ROUTE_SOCIAL_BROWSER = "social_browser/{appId}"
private const val ROUTE_ARCADE_GAMES = "arcade_games/{gameId}"
private const val ROUTE_MEDIA_EDITOR = "media_editor"
private const val ROUTE_PHONE_TRANSFER = "phone_transfer"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val vm: PdfStudioViewModel = viewModel()
            val themePreset by vm.themePreset.collectAsStateWithLifecycle()
            val appearanceConfig by vm.appearanceConfig.collectAsStateWithLifecycle()
            val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            PdfKrushnaTheme(
                themePreset = themePreset,
                appearanceConfig = appearanceConfig,
                language = appLanguage
            ) {
                val user = currentUser
                if (user == null) {
                    var showLoginThemeStudio by remember { mutableStateOf(false) }
                    CustomerAuthScreen(
                        onAuthSuccess = { /* authStateFlow updates automatically */ },
                        onToggleLanguage = vm::toggleLanguage,
                        onOpenThemeStudio = { showLoginThemeStudio = true }
                    )
                    if (showLoginThemeStudio) {
                        ThemeStudioBottomSheet(
                            activePreset = themePreset,
                            appearanceConfig = appearanceConfig,
                            onSelectPreset = vm::selectThemePreset,
                            onSetGlassStyle = vm::setGlassStyle,
                            onSetCornerStyle = vm::setCornerStyle,
                            onSetTextSizeScale = vm::setTextSizeScale,
                            onSetDynamicIsland = vm::setShowDynamicIsland,
                            onSetAmbientAura = vm::setAmbientAuraEnabled,
                            onSetHaptics = vm::setHapticsEnabled,
                            onResetDefaults = vm::resetAppearance,
                            onDismiss = { showLoginThemeStudio = false }
                        )
                    }
                } else {
                    // Key composition and Firestore ViewModel by uid for strict per-customer isolation
                    key(user.uid) {
                        val aiVm: GeminiAiViewModel = viewModel(key = "ai_${user.uid}")
                        val editorVm: PdfTextEditorViewModel = viewModel(key = "editor_${user.uid}")
                        val socialVm: SocialMediaHubViewModel = viewModel(key = "social_${user.uid}")
                        val mediaEditorVm: MediaEditorViewModel = viewModel(key = "media_${user.uid}")
                        val transferVm: PhoneTransferViewModel = viewModel(key = "transfer_${user.uid}")
                        val arcadeVm: ArcadeGamesViewModel = viewModel(key = "arcade_${user.uid}")
                        val vaultVm: CustomerVaultViewModel = viewModel(
                            key = "vault_${user.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val databaseId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(databaseId)
                                    CustomerVaultViewModel(
                                        repository = CustomerPdfRepository(db),
                                        currentUserId = user.uid
                                    )
                                }
                            }
                        )
                        LaunchedEffect(user.uid) {
                            vaultVm.syncCustomerProfile(user)
                        }
                        PdfKrushnaAppShell(
                            currentUser = user,
                            vm = vm,
                            aiVm = aiVm,
                            editorVm = editorVm,
                            socialVm = socialVm,
                            mediaEditorVm = mediaEditorVm,
                            transferVm = transferVm,
                            arcadeVm = arcadeVm,
                            vaultVm = vaultVm
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfKrushnaAppShell(
    currentUser: FirebaseUser,
    vm: PdfStudioViewModel,
    aiVm: GeminiAiViewModel,
    editorVm: PdfTextEditorViewModel,
    socialVm: SocialMediaHubViewModel,
    mediaEditorVm: MediaEditorViewModel,
    transferVm: PhoneTransferViewModel,
    arcadeVm: ArcadeGamesViewModel,
    vaultVm: CustomerVaultViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopChrome = currentRoute in setOf(ROUTE_STUDIO, ROUTE_AI_STUDIO, ROUTE_CATEGORIES, ROUTE_FAVORITES, ROUTE_FILES)

    val strings = LocalStudioStrings.current
    val glass = LocalGlassTokens.current
    var showQuickActions by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }

    val topDestinations = remember(strings) {
        listOf(
            FloatingDockDestination(ROUTE_STUDIO, strings.navStudio, Icons.Filled.HomeRepairService, Icons.Outlined.HomeRepairService, "nav_studio"),
            FloatingDockDestination(ROUTE_AI_STUDIO, strings.navAi, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_studio"),
            FloatingDockDestination(ROUTE_CATEGORIES, strings.navSuites, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_categories"),
            FloatingDockDestination(ROUTE_FAVORITES, strings.navFavorites, Icons.Filled.Star, Icons.Outlined.StarBorder, "nav_favorites"),
            FloatingDockDestination(ROUTE_FILES, strings.navVault, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_files")
        )
    }

    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val filteredTools by vm.filteredTools.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteToolIds.collectAsStateWithLifecycle()
    val recentTools by vm.recentTools.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val themePreset by vm.themePreset.collectAsStateWithLifecycle()
    val appearanceConfig by vm.appearanceConfig.collectAsStateWithLifecycle()
    val activeWorkspace by vm.activeWorkspace.collectAsStateWithLifecycle()

    val vaultState by vaultVm.vaultState.collectAsStateWithLifecycle()
    val vaultSaving by vaultVm.isSaving.collectAsStateWithLifecycle()
    val vaultBanner by vaultVm.statusBanner.collectAsStateWithLifecycle()
    val customerSavedCount = (vaultState as? CustomerVaultUiState.Success)?.pdfs?.size ?: 0

    val aiMode by aiVm.mode.collectAsStateWithLifecycle()
    val aiSelectedPdf by aiVm.selectedPdf.collectAsStateWithLifecycle()
    val aiScanLanguage by aiVm.scanOutputLanguage.collectAsStateWithLifecycle()
    val aiAnalysisState by aiVm.analysisState.collectAsStateWithLifecycle()
    val aiChatMessages by aiVm.chatMessages.collectAsStateWithLifecycle()
    val aiChatStreamState by aiVm.chatStreamState.collectAsStateWithLifecycle()
    val aiWriterState by aiVm.writerState.collectAsStateWithLifecycle()
    val aiTranslateState by aiVm.translateState.collectAsStateWithLifecycle()
    val aiExportedPdf by aiVm.exportedPdf.collectAsStateWithLifecycle()
    val editorUiState by editorVm.uiState.collectAsStateWithLifecycle()
    val socialUiState by socialVm.uiState.collectAsStateWithLifecycle()
    val mediaEditorUiState by mediaEditorVm.uiState.collectAsStateWithLifecycle()
    val transferUiState by transferVm.uiState.collectAsStateWithLifecycle()
    val arcadeHighScores by arcadeVm.highScores.collectAsStateWithLifecycle()

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_STUDIO) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openToolScreen(toolId: String) {
        vm.openTool(toolId)
        navController.navigate("tool/$toolId")
    }

    fun openPdfViewer(file: File) {
        val encoded = Uri.encode(file.absolutePath)
        navController.navigate("viewer/$encoded")
    }

    fun openTextEditor(file: File? = null) {
        if (file != null) {
            editorVm.openPdfFile(file)
        } else {
            editorVm.closeDocument()
        }
        navController.navigate(ROUTE_TEXT_EDITOR)
    }

    fun scanPdfWithAi(file: File) {
        aiVm.openPdfInAiScanner(file, autoScan = true)
        navigateTop(ROUTE_AI_STUDIO)
    }

    fun openSocialAppInApp(appId: String) {
        navController.navigate("social_browser/${Uri.encode(appId)}")
    }

    fun openArcadeGame(gameId: String) {
        navController.navigate("arcade_games/${Uri.encode(gameId)}")
    }

    AmbientGradientBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = if (showTopChrome) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (showTopChrome) Modifier.statusBarsPadding() else Modifier)
                    ) {
                        if (showTopChrome && useRail) {
                            NavigationRail(containerColor = glass.glassDockFill) {
                                topDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTop(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_STUDIO,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ROUTE_STUDIO) {
                                StudioHomeScreen(
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    filteredTools = filteredTools,
                                    favoriteIds = favoriteIds,
                                    recentTools = recentTools,
                                    vaultCount = customerSavedCount,
                                    themeMode = themeMode,
                                    onSearchChange = vm::updateSearch,
                                    onSelectCategory = vm::selectCategory,
                                    onOpenTool = { openToolScreen(it.id) },
                                    onToggleFavorite = vm::toggleFavorite,
                                    onCycleTheme = { showThemeStudio = true },
                                    onToggleLanguage = vm::toggleLanguage,
                                    onOpenVault = { navigateTop(ROUTE_FILES) },
                                    onOpenFavorites = { navigateTop(ROUTE_FAVORITES) },
                                    onOpenGeminiAi = {
                                        aiVm.selectMode(AiStudioMode.ANALYZE)
                                        navigateTop(ROUTE_AI_STUDIO)
                                    },
                                    onOpenTextEditor = { openTextEditor(null) },
                                    onOpenSocialHub = { navController.navigate(ROUTE_SOCIAL_HUB) },
                                    onOpenSocialAppInApp = ::openSocialAppInApp,
                                    onOpenArcadeGame = ::openArcadeGame,
                                    onOpenMediaEditor = { navController.navigate(ROUTE_MEDIA_EDITOR) },
                                    onOpenPhoneTransfer = { navController.navigate(ROUTE_PHONE_TRANSFER) },
                                    customerName = currentUser.displayName ?: currentUser.email,
                                    onOpenAccount = { showAccountSheet = true }
                                )
                            }

                            composable(ROUTE_AI_STUDIO) {
                                GeminiAiStudioScreen(
                                    mode = aiMode,
                                    selectedPdf = aiSelectedPdf,
                                    scanOutputLanguage = aiScanLanguage,
                                    analysisState = aiAnalysisState,
                                    chatMessages = aiChatMessages,
                                    chatStreamState = aiChatStreamState,
                                    writerState = aiWriterState,
                                    translateState = aiTranslateState,
                                    exportedPdf = aiExportedPdf,
                                    onSelectMode = aiVm::selectMode,
                                    onSelectScanLanguage = aiVm::setScanOutputLanguage,
                                    onAttachPdfUri = aiVm::attachPdfUri,
                                    onAttachSamplePdf = aiVm::attachSamplePdf,
                                    onRunAnalysis = aiVm::runStructuredAnalysis,
                                    onExportScanReport = { analysis ->
                                        aiVm.exportScanReportToPdf(analysis) { exportedFile ->
                                            vm.refreshWorkspaceFiles()
                                            vaultVm?.saveGeneratedFile(
                                                context = context,
                                                file = exportedFile,
                                                mimeType = "application/pdf",
                                                toolName = "AI Scan Report",
                                                pageCount = PdfGraphicsHelpers.getPdfPageCount(exportedFile),
                                                summary = analysis.executiveSummary.take(180)
                                            )
                                        }
                                    },
                                    onSendChat = aiVm::sendChatMessage,
                                    onClearChat = aiVm::clearChat,
                                    onGenerateDraft = aiVm::generateDocumentDraft,
                                    onTranslatePdf = aiVm::translateAttachedPdf,
                                    onExportTextToPdf = { title, body ->
                                        aiVm.exportTextToPdf(title, body) { exportedFile ->
                                            vm.refreshWorkspaceFiles()
                                            vaultVm?.saveGeneratedFile(
                                                context = context,
                                                file = exportedFile,
                                                mimeType = "application/pdf",
                                                toolName = "AI Writer PDF",
                                                pageCount = PdfGraphicsHelpers.getPdfPageCount(exportedFile),
                                                summary = title.take(160)
                                            )
                                        }
                                    },
                                    onOpenTool = { openToolScreen(it.id) },
                                    onPreviewPdf = ::openPdfViewer
                                )
                            }

                            composable(ROUTE_CATEGORIES) {
                                CategoriesScreen(
                                    onOpenCategory = { cat ->
                                        vm.selectCategory(cat)
                                        vm.updateSearch("")
                                        navigateTop(ROUTE_STUDIO)
                                    }
                                )
                            }

                            composable(ROUTE_FAVORITES) {
                                FavoritesScreen(
                                    favoriteIds = favoriteIds,
                                    onOpenTool = { openToolScreen(it.id) },
                                    onToggleFavorite = vm::toggleFavorite
                                )
                            }

                            composable(ROUTE_FILES) {
                                FilesVaultScreen(
                                    vaultState = vaultState,
                                    customerEmail = currentUser.email ?: currentUser.displayName,
                                    isSaving = vaultSaving,
                                    statusBanner = vaultBanner,
                                    onClearBanner = vaultVm::clearStatusBanner,
                                    onUploadPdfUri = { uri -> vaultVm.importPdfUriToAccount(context, uri) },
                                    onOpenPdfDoc = { doc, onReady, onUnavailable ->
                                        vaultVm.openMaterializedFile(context, doc, onReady, onUnavailable)
                                    },
                                    onPreviewPdf = ::openPdfViewer,
                                    onDeleteDoc = { doc -> vaultVm.deleteCustomerPdf(context, doc) },
                                    onScanWithAi = ::scanPdfWithAi,
                                    onEditPdf = { file -> openTextEditor(file) }
                                )
                            }

                            composable(
                                route = ROUTE_TOOL,
                                arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                            ) { entry ->
                                val toolId = entry.arguments?.getString("toolId").orEmpty()
                                LaunchedEffect(toolId) {
                                    if (activeWorkspace?.tool?.id != toolId) {
                                        vm.openTool(toolId)
                                    }
                                }
                                val ws = activeWorkspace
                                if (ws != null && ws.tool.id == toolId) {
                                    ToolWorkspaceScreen(
                                        workspace = ws,
                                        isFavorite = ws.tool.id in favoriteIds,
                                        onBack = { navController.popBackStack() },
                                        onToggleFavorite = { vm.toggleFavorite(ws.tool.id) },
                                        onAttachPdfs = vm::attachPdfUris,
                                        onAttachSamplePdf = vm::attachSamplePdf,
                                        onRemovePdfAt = vm::removeInputPdfAt,
                                        onAttachImages = vm::attachImages,
                                        onParam1Change = vm::updateParam1,
                                        onParam2Change = vm::updateParam2,
                                        onRunTool = {
                                            vm.runActiveTool { execResult, toolName ->
                                                vaultVm?.saveGeneratedFile(
                                                    context = context,
                                                    file = execResult.outputFile,
                                                    mimeType = execResult.mimeType,
                                                    toolName = toolName,
                                                    pageCount = execResult.pageCount,
                                                    summary = execResult.summary
                                                )
                                            }
                                        },
                                        onPreviewPdf = ::openPdfViewer,
                                        onScanWithAi = ::scanPdfWithAi
                                    )
                                }
                            }

                            composable(
                                route = ROUTE_VIEWER,
                                arguments = listOf(navArgument("filePath") { type = NavType.StringType })
                            ) { entry ->
                                val path = Uri.decode(entry.arguments?.getString("filePath").orEmpty())
                                PdfViewerScreen(
                                    pdfFile = File(path),
                                    onBack = { navController.popBackStack() },
                                    onEditPdf = { file -> openTextEditor(file) }
                                )
                            }

                            composable(ROUTE_TEXT_EDITOR) {
                                PdfTextEditorScreen(
                                    uiState = editorUiState,
                                    onBack = { navController.popBackStack() },
                                    onPickPdfUri = editorVm::openPdfUri,
                                    onCreateBlankPdf = editorVm::openBlankA4Document,
                                    onOpenSamplePdf = editorVm::openSampleDocument,
                                    onSelectMode = editorVm::setMode,
                                    onGoToPage = editorVm::goToPage,
                                    onAddBlankPage = editorVm::addBlankPage,
                                    onSelectElement = editorVm::selectElement,
                                    onAddTextAt = { x, y, whiteout ->
                                        editorVm.addTextAnnotation(
                                            xNorm = x,
                                            yNorm = y,
                                            initialText = if (whiteout) "Replacement text" else "Tap to edit text",
                                            withWhiteoutCover = whiteout
                                        )
                                    },
                                    onUpdateSelectedText = editorVm::updateSelectedText,
                                    onUpdateSelectedTextCommitted = editorVm::updateSelectedTextCommitted,
                                    onMoveText = editorVm::moveTextAnnotation,
                                    onAddHighlightAt = editorVm::addHighlightAnnotation,
                                    onUpdateSelectedHighlight = editorVm::updateSelectedHighlight,
                                    onMoveHighlight = editorVm::moveHighlightAnnotation,
                                    onAddStamp = { preset -> editorVm.addStampAnnotation(preset) },
                                    onUpdateSelectedStamp = editorVm::updateSelectedStamp,
                                    onMoveStamp = editorVm::moveStampAnnotation,
                                    onCommitStroke = editorVm::addInkStroke,
                                    onSetPenColor = editorVm::setPenColor,
                                    onSetPenWidth = editorVm::setPenWidth,
                                    onSetHighlightColor = editorVm::setHighlightColor,
                                    onDeleteSelected = editorVm::deleteSelectedElement,
                                    onClearPageEdits = editorVm::clearCurrentPageEdits,
                                    onUndo = editorVm::undo,
                                    onRedo = editorVm::redo,
                                    onClearStatus = editorVm::clearStatusMessage,
                                    onExportPdf = {
                                        editorVm.exportEditedPdf { exportedFile, pages, summary ->
                                            vm.refreshWorkspaceFiles()
                                            vaultVm?.saveGeneratedFile(
                                                context = context,
                                                file = exportedFile,
                                                mimeType = "application/pdf",
                                                toolName = "PDF Text Editor",
                                                pageCount = pages,
                                                summary = summary
                                            )
                                        }
                                    },
                                    onPreviewPdf = ::openPdfViewer
                                )
                            }

                            composable(ROUTE_SOCIAL_HUB) {
                                SocialMediaHubScreen(
                                    uiState = socialUiState,
                                    onBack = { navController.popBackStack() },
                                    onSelectTab = socialVm::selectTab,
                                    onUrlChange = socialVm::updateUrlInput,
                                    onStartDownload = socialVm::startDirectDownload,
                                    onConnectStatusFolder = socialVm::connectStatusFolder,
                                    onRefreshStatuses = socialVm::refreshConnectedStatusFolder,
                                    onSelectStatusFilter = socialVm::setStatusFilter,
                                    onSaveStatus = socialVm::saveStatusItem,
                                    onImportPickedMedia = socialVm::importPickedMedia,
                                    onSaveToGallery = socialVm::saveFileToGallery,
                                    onDeleteSaved = socialVm::deleteSavedMedia,
                                    onClearBanner = socialVm::clearBanner,
                                    onYtUrlChange = socialVm::updateYtUrlInput,
                                    onInspectYouTubeLink = { socialVm.inspectYouTubeLink() },
                                    onOpenUrlInYouTubeToolkit = { url ->
                                        socialVm.inspectYouTubeLink(urlOverride = url, switchToTab = true)
                                    },
                                    onSaveYtThumbnail = socialVm::saveActiveYtThumbnail,
                                    onToggleYtBookmark = socialVm::toggleBookmarkActiveYt,
                                    onSelectYtBookmark = socialVm::selectYtBookmark,
                                    onRemoveYtBookmark = socialVm::removeYtBookmark,
                                    onGenerateYtNotes = socialVm::generateYtAiNotes,
                                    onExportYtNotesPdf = {
                                        socialVm.exportYtNotesToPdf { pdfFile, videoInfo ->
                                            vm.refreshWorkspaceFiles()
                                            vaultVm.saveGeneratedFile(
                                                context = context,
                                                file = pdfFile,
                                                mimeType = "application/pdf",
                                                toolName = "YouTube AI Notes",
                                                pageCount = 1,
                                                summary = "${videoInfo.title} • ${videoInfo.authorName}"
                                            )
                                        }
                                    },
                                    onPreviewPdf = ::openPdfViewer,
                                    onOpenSocialAppInApp = ::openSocialAppInApp
                                )
                            }

                            composable(
                                route = ROUTE_SOCIAL_BROWSER,
                                arguments = listOf(navArgument("appId") { type = NavType.StringType })
                            ) { entry ->
                                val appId = entry.arguments?.getString("appId") ?: "instagram"
                                InAppSocialBrowserScreen(
                                    initialAppId = appId,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_ARCADE_GAMES,
                                arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                            ) { entry ->
                                val rawId = entry.arguments?.getString("gameId")
                                ArcadeGamesScreen(
                                    initialGameId = if (rawId == "hub") null else rawId,
                                    highScores = arcadeHighScores,
                                    onRecordScore = arcadeVm::recordScore,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_MEDIA_EDITOR) {
                                MediaEditorStudioScreen(
                                    uiState = mediaEditorUiState,
                                    onBack = { navController.popBackStack() },
                                    onSelectMode = mediaEditorVm::setMode,
                                    onLoadPhotoUri = mediaEditorVm::loadPhotoFromUri,
                                    onLoadSamplePhoto = mediaEditorVm::loadSamplePhoto,
                                    onSelectPhotoTab = mediaEditorVm::setPhotoTab,
                                    onUpdatePhotoParams = mediaEditorVm::updatePhotoParams,
                                    onRotatePhoto90 = mediaEditorVm::rotatePhoto90,
                                    onFlipPhotoH = mediaEditorVm::toggleFlipHorizontal,
                                    onFlipPhotoV = mediaEditorVm::toggleFlipVertical,
                                    onAddDrawStroke = mediaEditorVm::addDrawStroke,
                                    onSetBrushColor = mediaEditorVm::setDrawBrushColor,
                                    onSetBrushWidth = mediaEditorVm::setDrawBrushWidth,
                                    onUndoStroke = mediaEditorVm::undoLastStroke,
                                    onClearStrokes = mediaEditorVm::clearAllStrokes,
                                    onUndoPhoto = mediaEditorVm::undoPhotoEdit,
                                    onResetPhoto = mediaEditorVm::resetPhotoEdits,
                                    onExportPhoto = { mediaEditorVm.exportEditedPhoto(saveToGallery = true) },
                                    onExportPhotoAsPdf = {
                                        mediaEditorVm.exportEditedPhotoAsPdf { pdfFile ->
                                            vm.refreshWorkspaceFiles()
                                            vaultVm.saveGeneratedFile(
                                                context = context,
                                                file = pdfFile,
                                                mimeType = "application/pdf",
                                                toolName = "Photo Editor PDF",
                                                pageCount = 1,
                                                summary = "Edited HD photo exported as PDF"
                                            )
                                        }
                                    },
                                    onLoadVideoUri = mediaEditorVm::loadVideoFromUri,
                                    onUpdateTrimRange = mediaEditorVm::updateTrimRange,
                                    onSetMuteVideoAudio = mediaEditorVm::setMuteVideoAudio,
                                    onRotateVideo90 = mediaEditorVm::rotateVideo90,
                                    onSetVideoSpeed = mediaEditorVm::setVideoSpeed,
                                    onExportVideo = { mediaEditorVm.exportEditedVideo(saveToGallery = true) },
                                    onExtractAudio = { mediaEditorVm.extractAudioTrack(saveToGallery = true) },
                                    onCaptureFrame = mediaEditorVm::captureVideoFrame,
                                    onSaveCapturedFrame = mediaEditorVm::saveCapturedFrameToGallery,
                                    onEditCapturedFrameInPhotoEditor = mediaEditorVm::editCapturedFrameInPhotoEditor,
                                    onOpenExtractedAudioInEditor = mediaEditorVm::openLastAudioInEditor,
                                    onLoadAudioUri = mediaEditorVm::loadAudioFromUri,
                                    onLoadSecondMergeAudioUri = mediaEditorVm::loadMergeSecondAudio,
                                    onClearSecondMergeAudio = mediaEditorVm::clearMergeSecondAudio,
                                    onLoadSampleAudio = mediaEditorVm::loadSampleAudio,
                                    onStartVoiceRecording = mediaEditorVm::startVoiceRecording,
                                    onStopVoiceRecording = mediaEditorVm::stopVoiceRecording,
                                    onSelectAudioTab = mediaEditorVm::setAudioTab,
                                    onUpdateAudioParams = mediaEditorVm::updateAudioParams,
                                    onUpdateAudioTrimRange = mediaEditorVm::updateAudioTrimRange,
                                    onResetAudio = mediaEditorVm::resetAudioParams,
                                    onExportAudio = { mediaEditorVm.exportEditedAudio(saveToGallery = true) },
                                    onSaveLastExportToGallery = mediaEditorVm::saveLastExportToGallery,
                                    onClearStatus = mediaEditorVm::clearStatus,
                                    onPreviewPdf = ::openPdfViewer
                                )
                            }

                            composable(ROUTE_PHONE_TRANSFER) {
                                PhoneTransferScreen(
                                    uiState = transferUiState,
                                    onBack = { navController.popBackStack() },
                                    onSelectTab = transferVm::setTab,
                                    onRefreshNetwork = transferVm::refreshNetworkAndHistory,
                                    onAddOutgoingUris = transferVm::addOutgoingUris,
                                    onRemoveOutgoingItem = transferVm::removeOutgoingItem,
                                    onClearOutgoing = transferVm::clearOutgoingFiles,
                                    onStartServer = transferVm::startTransferServer,
                                    onStopServer = transferVm::stopTransferServer,
                                    onStartRadar = transferVm::startPeerRadar,
                                    onStopRadar = transferVm::stopPeerRadar,
                                    onUpdateManualAddress = transferVm::updateManualPeerAddress,
                                    onConnectManualAddress = transferVm::connectToPeerAddress,
                                    onConnectPeer = { peer -> transferVm.connectToHostAndPort(peer.host, peer.port) },
                                    onPushToPeer = { peer -> transferVm.pushOutgoingFilesToPeer(peer.host, peer.port, peer.displayLabel) },
                                    onDisconnectPeer = transferVm::disconnectPeer,
                                    onDownloadAllFromPeer = transferVm::downloadAllFromConnectedPeer,
                                    onSaveReceivedToDownloads = transferVm::saveReceivedToDownloads,
                                    onDeleteReceivedFile = transferVm::deleteReceivedFile,
                                    onPreviewPdf = ::openPdfViewer,
                                    onClearStatus = transferVm::clearStatus
                                )
                            }
                        }
                    }

                    // Quick Action FAB floating cleanly above the Glass Dock
                    AnimatedVisibility(
                        visible = showTopChrome && currentRoute != ROUTE_AI_STUDIO,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (useRail) 20.dp else 94.dp)
                    ) {
                        QuickActionFab(onClick = { showQuickActions = true })
                    }

                    // Floating Glass Bottom Navigation Dock (Compact handhelds)
                    if (showTopChrome && !useRail) {
                        FloatingGlassBottomDock(
                            destinations = topDestinations,
                            currentRoute = currentRoute,
                            onNavigate = ::navigateTop,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            if (showQuickActions) {
                QuickActionsBottomSheet(
                    onDismiss = { showQuickActions = false },
                    onLaunchTool = ::openToolScreen,
                    onOpenGeminiAi = {
                        aiVm.selectMode(AiStudioMode.ANALYZE)
                        navigateTop(ROUTE_AI_STUDIO)
                    },
                    onOpenTextEditor = { openTextEditor(null) },
                    onOpenSocialHub = { navController.navigate(ROUTE_SOCIAL_HUB) },
                    onOpenMediaEditor = { navController.navigate(ROUTE_MEDIA_EDITOR) },
                    onOpenPhoneTransfer = { navController.navigate(ROUTE_PHONE_TRANSFER) }
                )
            }

            if (showThemeStudio) {
                ThemeStudioBottomSheet(
                    activePreset = themePreset,
                    appearanceConfig = appearanceConfig,
                    onSelectPreset = vm::selectThemePreset,
                    onSetGlassStyle = vm::setGlassStyle,
                    onSetCornerStyle = vm::setCornerStyle,
                    onSetTextSizeScale = vm::setTextSizeScale,
                    onSetDynamicIsland = vm::setShowDynamicIsland,
                    onSetAmbientAura = vm::setAmbientAuraEnabled,
                    onSetHaptics = vm::setHapticsEnabled,
                    onResetDefaults = vm::resetAppearance,
                    onDismiss = { showThemeStudio = false }
                )
            }

            if (showAccountSheet) {
                CustomerAccountBottomSheet(
                    user = currentUser,
                    savedPdfCount = customerSavedCount,
                    onSignOut = {
                        signOutCustomer(credentialManager = credentialManager, scope = scope)
                    },
                    onDismiss = { showAccountSheet = false }
                )
            }
        }
    }
}
