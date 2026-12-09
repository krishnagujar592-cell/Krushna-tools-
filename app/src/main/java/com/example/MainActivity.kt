package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FilesVaultScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.theme.PdfKrushnaTheme
import com.example.viewmodel.PdfStudioViewModel
import java.io.File

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_CATEGORIES = "categories"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_FILES = "files"
private const val ROUTE_TOOL = "tool/{toolId}"
private const val ROUTE_VIEWER = "viewer/{filePath}"

private data class TopNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    TopNavItem(ROUTE_STUDIO, R.string.nav_studio, Icons.Filled.HomeRepairService, Icons.Outlined.HomeRepairService, "nav_studio"),
    TopNavItem(ROUTE_CATEGORIES, R.string.nav_categories, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_categories"),
    TopNavItem(ROUTE_FAVORITES, R.string.nav_favorites, Icons.Filled.Star, Icons.Outlined.StarBorder, "nav_favorites"),
    TopNavItem(ROUTE_FILES, R.string.nav_files, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_files")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PdfStudioViewModel = viewModel()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            PdfKrushnaTheme(themeMode = themeMode) {
                PdfKrushnaAppShell(vm = vm)
            }
        }
    }
}

@Composable
private fun PdfKrushnaAppShell(vm: PdfStudioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopChrome = currentRoute in setOf(ROUTE_STUDIO, ROUTE_CATEGORIES, ROUTE_FAVORITES, ROUTE_FILES)

    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val filteredTools by vm.filteredTools.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteToolIds.collectAsStateWithLifecycle()
    val recentTools by vm.recentTools.collectAsStateWithLifecycle()
    val workspaceFiles by vm.workspaceFiles.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val activeWorkspace by vm.activeWorkspace.collectAsStateWithLifecycle()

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopChrome && !useRail) {
                    NavigationBar {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopChrome && useRail) {
                    NavigationRail {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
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
                            vaultCount = workspaceFiles.size,
                            themeMode = themeMode,
                            onSearchChange = vm::updateSearch,
                            onSelectCategory = vm::selectCategory,
                            onOpenTool = { openToolScreen(it.id) },
                            onToggleFavorite = vm::toggleFavorite,
                            onCycleTheme = vm::cycleTheme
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
                            files = workspaceFiles,
                            onPreviewPdf = ::openPdfViewer,
                            onDeleteFile = vm::deleteWorkspaceFile
                        )
                    }

                    composable(
                        route = ROUTE_TOOL,
                        arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                    ) { entry ->
                        val toolId = entry.arguments?.getString("toolId").orEmpty()
                        androidx.compose.runtime.LaunchedEffect(toolId) {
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
                                onRunTool = vm::runActiveTool,
                                onPreviewPdf = ::openPdfViewer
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
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
