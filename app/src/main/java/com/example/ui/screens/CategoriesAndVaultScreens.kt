package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.ToolCatalog
import com.example.engine.PdfGraphicsHelpers
import com.example.model.PdfTool
import com.example.model.ToolCategory
import com.example.model.WorkspaceFile
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioToolCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalStudioStrings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CategoriesScreen(
    onOpenCategory: (ToolCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val lang = LocalAppLanguage.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 260.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("categories_grid"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 124.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.suitesHeader,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.suitesSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(ToolCategory.entries) { category ->
            val accent = Color(category.accentHex)
            val suiteTools = remember(category) { ToolCatalog.byCategory(category) }
            LuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_card_${category.id}"),
                cornerRadius = 22.dp,
                accentTint = accent,
                onClick = { onOpenCategory(category) }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(category.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${suiteTools.size} Tools",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.categoryFullTitle(category, lang),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suiteTools.take(2).forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = sample.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    favoriteIds: Set<String>,
    onOpenTool: (PdfTool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val favoriteTools = remember(favoriteIds) {
        ToolCatalog.allTools.filter { it.id in favoriteIds }
    }

    if (favoriteTools.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 96.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioEmptyState(
                icon = Icons.Filled.Star,
                title = strings.favoritesEmptyTitle,
                description = strings.favoritesEmptyDesc
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            modifier = modifier
                .fillMaxSize()
                .testTag("favorites_grid"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 124.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.favoritesHeader,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${favoriteTools.size} pinned tool(s) ready for instant launch.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(favoriteTools, key = { it.id }) { tool ->
                StudioToolCard(
                    tool = tool,
                    isFavorite = true,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) }
                )
            }
        }
    }
}

@Composable
fun FilesVaultScreen(
    vaultState: com.example.viewmodel.CustomerVaultUiState,
    customerEmail: String?,
    isSaving: Boolean,
    statusBanner: String?,
    onClearBanner: () -> Unit,
    onUploadPdfUri: (android.net.Uri) -> Unit,
    onOpenPdfDoc: (com.example.data.CustomerPdfDoc, (File) -> Unit, (String) -> Unit) -> Unit,
    onPreviewPdf: (File) -> Unit,
    onDeleteDoc: (com.example.data.CustomerPdfDoc) -> Unit,
    onScanWithAi: (File) -> Unit = {},
    onEditPdf: (File) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val lang = LocalAppLanguage.current
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }
    var actionNotice by remember { mutableStateOf<String?>(null) }

    val uploadPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onUploadPdfUri(uri)
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val src = pendingSaveFile ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                }
            }
        }
        pendingSaveFile = null
    }

    fun shareFile(file: File, mimeType: String) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("files_vault_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.vaultHeader,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (lang == com.example.model.AppLanguage.MARATHI) {
                        "लॉगिन अकाउंट: ${customerEmail ?: "Private Customer"} • तुमच्या सर्व PDF फक्त इथे सेव्ह राहतात."
                    } else {
                        "Signed in as ${customerEmail ?: "Customer"} • Your PDFs are saved privately inside your login."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = { uploadPdfPicker.launch(arrayOf("application/pdf")) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_pdf_to_account_btn")
                ) {
                    com.example.ui.components.CustomPdfLogoIcon(
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isSaving) {
                            if (lang == com.example.model.AppLanguage.MARATHI) "अकाउंटमध्ये सेव्ह होत आहे…" else "Saving to your account…"
                        } else {
                            if (lang == com.example.model.AppLanguage.MARATHI) "माझ्या लॉगिनमध्ये PDF सेव्ह करा" else "Upload & Save PDF to My Account"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val banner = statusBanner ?: actionNotice
                if (!banner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "OK",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .let { mod ->
                                        mod
                                    }
                            )
                        }
                    }
                    androidx.compose.runtime.LaunchedEffect(banner) {
                        kotlinx.coroutines.delay(3500)
                        onClearBanner()
                        actionNotice = null
                    }
                }
            }
        }

        when (vaultState) {
            is com.example.viewmodel.CustomerVaultUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.CircularProgressIndicator()
                    }
                }
            }

            is com.example.viewmodel.CustomerVaultUiState.Error -> {
                item {
                    StudioEmptyState(
                        icon = Icons.Filled.FolderOpen,
                        title = if (lang == com.example.model.AppLanguage.MARATHI) "लोड करताना अडचण आली" else "Could Not Load Vault",
                        description = vaultState.message
                    )
                }
            }

            is com.example.viewmodel.CustomerVaultUiState.Success -> {
                val docs = vaultState.pdfs
                if (docs.isEmpty()) {
                    item {
                        StudioEmptyState(
                            icon = Icons.Filled.FolderOpen,
                            title = strings.vaultEmptyTitle,
                            description = if (lang == com.example.model.AppLanguage.MARATHI) {
                                "कोणतेही PDF टूल चालवा किंवा वरच्या बटणाने PDF अपलोड करा — ते थेट तुमच्या लॉगिनमध्ये सेव्ह होईल."
                            } else {
                                "Run any PDF tool or upload a PDF above — every file will be saved securely inside your personal login."
                            }
                        )
                    }
                } else {
                    items(docs, key = { it.id }) { doc ->
                        val isPdf = doc.mimeType == "application/pdf"
                        val icon = when {
                            isPdf -> Icons.Filled.PictureAsPdf
                            doc.mimeType.startsWith("image/") -> Icons.Filled.Image
                            doc.mimeType == "application/zip" -> Icons.Filled.FolderZip
                            else -> Icons.Filled.Description
                        }
                        val tint = when {
                            isPdf -> Color(0xFFC9312B)
                            doc.mimeType.startsWith("image/") -> Color(0xFF0E6B74)
                            doc.mimeType == "application/zip" -> Color(0xFFD97706)
                            else -> Color(0xFF4F46E5)
                        }

                        LuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_file_${doc.fileName}"),
                            cornerRadius = 20.dp,
                            accentTint = tint
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isPdf) {
                                            com.example.ui.components.CustomPdfLogoIcon(
                                                modifier = Modifier.size(24.dp)
                                            )
                                        } else {
                                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = doc.fileName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val displayTime = (doc.updatedAt ?: doc.createdAt)?.toDate() ?: Date()
                                        val meta = buildString {
                                            append(PdfGraphicsHelpers.formatBytes(doc.sizeBytes))
                                            if (doc.pageCount > 0) append(" • ${doc.pageCount} pg")
                                            append(" • ${doc.toolName}")
                                            append(" • ${dateFmt.format(displayTime)}")
                                        }
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteDoc(doc) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_file_${doc.fileName}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = if (doc.cloudBackedUp) {
                                                if (lang == com.example.model.AppLanguage.MARATHI) "क्लाउड सेव्ह ✓" else "Cloud Saved ✓"
                                            } else {
                                                if (lang == com.example.model.AppLanguage.MARATHI) "लॉगिन व्हॉल्ट ✓" else "Account Vault ✓"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (doc.summary.isNotBlank()) {
                                        Text(
                                            text = doc.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isPdf) {
                                        FilledTonalButton(
                                            onClick = {
                                                onOpenPdfDoc(doc, { file -> onPreviewPdf(file) }, { msg -> actionNotice = msg })
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("preview_file_${doc.fileName}")
                                        ) {
                                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(strings.previewLabel)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onOpenPdfDoc(
                                                doc,
                                                { file ->
                                                    pendingSaveFile = file
                                                    saveLauncher.launch(doc.fileName)
                                                },
                                                { msg -> actionNotice = msg }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(strings.saveLabel)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onOpenPdfDoc(
                                                doc,
                                                { file -> shareFile(file, doc.mimeType) },
                                                { msg -> actionNotice = msg }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(strings.shareLabel)
                                    }
                                }

                                if (isPdf) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                onOpenPdfDoc(doc, { file -> onEditPdf(file) }, { msg -> actionNotice = msg })
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("edit_pdf_file_${doc.fileName}"),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(strings.editPdfLabel, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                onOpenPdfDoc(doc, { file -> onScanWithAi(file) }, { msg -> actionNotice = msg })
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ai_scan_file_${doc.fileName}"),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        ) {
                                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(strings.scanWithAiLabel, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
