package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.engine.PdfGraphicsHelpers
import com.example.model.ToolExecutionResult
import com.example.model.ToolInputKind
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalStudioStrings
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ActiveToolWorkspace
import com.example.viewmodel.ToolRunState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolWorkspaceScreen(
    workspace: ActiveToolWorkspace,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAttachPdfs: (List<android.net.Uri>, Boolean) -> Unit,
    onAttachSamplePdf: (Boolean) -> Unit,
    onRemovePdfAt: (Int) -> Unit,
    onAttachImages: (List<android.net.Uri>) -> Unit,
    onParam1Change: (String) -> Unit,
    onParam2Change: (String) -> Unit,
    onRunTool: () -> Unit,
    onPreviewPdf: (File) -> Unit,
    onScanWithAi: (File) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = LocalStudioStrings.current
    val tool = workspace.tool
    val accent = Color(tool.category.accentHex)

    val singlePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachPdfs(listOf(uri), false) }

    val multiPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onAttachPdfs(uris, true) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris -> if (uris.isNotEmpty()) onAttachImages(uris) }

    var pendingSaveResult by remember { mutableStateOf<ToolExecutionResult?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val res = pendingSaveResult
        if (destUri != null && res != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        res.outputFile.inputStream().use { it.copyTo(out) }
                    }
                }
                snackbarHostState.showSnackbar("Saved ${res.outputFile.name}")
            }
        }
        pendingSaveResult = null
    }

    fun shareResult(res: ToolExecutionResult) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", res.outputFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = res.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${res.outputFile.name}"))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tool #%03d • %s".format(tool.number, tool.category.title),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("workspace_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("workspace_fav_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = stringResource(R.string.action_toggle_favorite),
                            tint = if (isFavorite) Color(0xFFD9822B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Tool Description Banner
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.10f)),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(tool.category.iconKey),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.shortDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "100% private on-device processing",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }

                // Input Panel based on ToolInputKind
                when (tool.inputKind) {
                    ToolInputKind.SINGLE_PDF, ToolInputKind.MULTI_PDF, ToolInputKind.DUAL_PDF -> {
                        val isMulti = tool.inputKind != ToolInputKind.SINGLE_PDF
                        LuxuryGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isMulti) "Source PDF Documents" else "Source PDF Document",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (isMulti) multiPdfPicker.launch(arrayOf("application/pdf"))
                                            else singlePdfPicker.launch(arrayOf("application/pdf"))
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pick_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(if (isMulti) stringResource(R.string.action_pick_pdfs) else stringResource(R.string.action_pick_pdf))
                                    }
                                    OutlinedButton(
                                        onClick = { onAttachSamplePdf(isMulti) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("use_demo_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(stringResource(R.string.action_use_demo_pdf))
                                    }
                                }

                                if (workspace.pdfInputs.isEmpty()) {
                                    Text(
                                        text = "Pick any PDF from your device, or tap \"Use Sample PDF\" (or run directly to auto-load a crisp 4-page studio sample).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    workspace.pdfInputs.forEachIndexed { idx, file ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                com.example.ui.components.CustomPdfLogoIcon(
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = file.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${file.pageCount} pages • ${PdfGraphicsHelpers.formatBytes(file.sizeBytes)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onRemovePdfAt(idx) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Remove file")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ToolInputKind.IMAGES -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = "Select Gallery Photos", style = MaterialTheme.typography.titleMedium)
                                FilledTonalButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pick_images_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        if (workspace.imageUris.isEmpty()) stringResource(R.string.action_pick_images)
                                        else "${workspace.imageUris.size} Photo(s) Selected — Change"
                                    )
                                }
                                Text(
                                    text = "Uses Android Photo Picker (no storage permission required). Leave empty to generate a sample studio visual.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    ToolInputKind.TEXT_EDITOR, ToolInputKind.TEMPLATE_FORM, ToolInputKind.QR_DATA -> {
                        // Parameters below act as the full document builder inputs
                    }
                }

                // Dynamic Tool Parameters
                if (tool.param1Label != null || tool.param2Label != null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = "Tool Options & Content", style = MaterialTheme.typography.titleMedium)
                            if (tool.param1Label != null) {
                                OutlinedTextField(
                                    value = workspace.param1,
                                    onValueChange = onParam1Change,
                                    label = { Text(tool.param1Label) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("param1_input"),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                            if (tool.param2Label != null) {
                                OutlinedTextField(
                                    value = workspace.param2,
                                    onValueChange = onParam2Change,
                                    label = { Text(tool.param2Label) },
                                    minLines = 4,
                                    maxLines = 8,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("param2_input"),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }
                    }
                }

                // Primary Execute CTA
                val isRunning = workspace.runState is ToolRunState.Running
                Button(
                    onClick = onRunTool,
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("run_tool_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isRunning) stringResource(R.string.action_processing) else "${strings.runToolPrefix} ${tool.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }

                if (isRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp)),
                        color = accent
                    )
                }

                // Execution Result Panel
                when (val state = workspace.runState) {
                    is ToolRunState.Error -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    is ToolRunState.Success -> {
                        ResultShowcaseCard(
                            result = state.result,
                            onPreviewPdf = { onPreviewPdf(state.result.outputFile) },
                            onScanWithAi = { onScanWithAi(state.result.outputFile) },
                            onSave = {
                                pendingSaveResult = state.result
                                saveLauncher.launch(state.result.outputFile.name)
                            },
                            onShare = { shareResult(state.result) }
                        )
                    }

                    else -> Unit
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ResultShowcaseCard(
    result: ToolExecutionResult,
    onPreviewPdf: () -> Unit,
    onScanWithAi: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var previewBmp by remember(result.outputFile.absolutePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(result.outputFile.absolutePath) {
        previewBmp = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    result.mimeType == "application/pdf" -> PdfGraphicsHelpers.renderSinglePage(result.outputFile, 0, 1.0f)
                    result.mimeType.startsWith("image/") -> BitmapFactory.decodeFile(result.outputFile.absolutePath)
                    else -> null
                }
            }.getOrNull()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_result_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, Color(0xFF059669))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF059669))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.result_ready_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.outputFile.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = result.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricChip("Size: ${PdfGraphicsHelpers.formatBytes(result.outputSizeBytes)}")
                if (result.pageCount > 0) MetricChip("${result.pageCount} Pages")
                MetricChip(result.outputFile.extension.uppercase())
            }

            previewBmp?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Output preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF3EFE8))
                    )
                }
            }

            if (!result.reportText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.reportText,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (result.mimeType == "application/pdf") {
                    Button(
                        onClick = onPreviewPdf,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("result_preview_pdf_btn")
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.previewLabel)
                    }
                }
                FilledTonalButton(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_save_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(strings.saveLabel)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_share_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(strings.shareLabel)
                }
            }

            if (result.mimeType == "application/pdf") {
                FilledTonalButton(
                    onClick = onScanWithAi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_ai_scan_btn"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF0E6B74).copy(alpha = 0.16f),
                        contentColor = Color(0xFF0E6B74)
                    )
                ) {
                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(strings.aiAnalyzeBtn, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
