package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.AppLanguage
import com.example.model.EditorFontFamily
import com.example.model.EditorStampPreset
import com.example.model.EditorToolMode
import com.example.model.NormalizedPoint
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.PdfEditorBottomToolbar
import com.example.ui.components.PdfEditorContextualInspector
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.PdfTextEditorUiState
import com.example.viewmodel.SelectedElementType
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfTextEditorScreen(
    uiState: PdfTextEditorUiState,
    onBack: () -> Unit,
    onPickPdfUri: (android.net.Uri) -> Unit,
    onCreateBlankPdf: () -> Unit,
    onOpenSamplePdf: () -> Unit,
    onSelectMode: (EditorToolMode) -> Unit,
    onGoToPage: (Int) -> Unit,
    onAddBlankPage: () -> Unit,
    onSelectElement: (String?, SelectedElementType?) -> Unit,
    onAddTextAt: (Float, Float, Boolean) -> Unit,
    onUpdateSelectedText: ((com.example.model.PdfTextAnnotation) -> com.example.model.PdfTextAnnotation) -> Unit,
    onUpdateSelectedTextCommitted: ((com.example.model.PdfTextAnnotation) -> com.example.model.PdfTextAnnotation) -> Unit,
    onMoveText: (String, Float, Float) -> Unit,
    onAddHighlightAt: (Float, Float) -> Unit,
    onUpdateSelectedHighlight: ((com.example.model.PdfHighlightAnnotation) -> com.example.model.PdfHighlightAnnotation) -> Unit,
    onMoveHighlight: (String, Float, Float) -> Unit,
    onAddStamp: (EditorStampPreset) -> Unit,
    onUpdateSelectedStamp: ((com.example.model.PdfStampAnnotation) -> com.example.model.PdfStampAnnotation) -> Unit,
    onMoveStamp: (String, Float, Float) -> Unit,
    onCommitStroke: (List<NormalizedPoint>) -> Unit,
    onSetPenColor: (Long) -> Unit,
    onSetPenWidth: (Float) -> Unit,
    onSetHighlightColor: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onClearPageEdits: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearStatus: () -> Unit,
    onExportPdf: () -> Unit,
    onPreviewPdf: (File) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val saveDeviceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val src = uiState.exportedFile ?: return@rememberLauncherForActivityResult
        if (destUri != null && src.exists()) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                }
            }
        }
    }

    fun sharePdf(file: File) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = glass.glassDockFill),
                title = {
                    Column {
                        Text(
                            text = uiState.documentTitle.ifBlank {
                                if (lang == AppLanguage.MARATHI) "PDF टेक्स्ट एडिटर" else "PDF Text Editor"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.sourceFile != null) {
                            Text(
                                text = if (lang == AppLanguage.MARATHI) {
                                    "पान ${uiState.currentPage + 1} / ${uiState.totalPageCount} • ${uiState.snapshot.totalEditsCount} बदल"
                                } else {
                                    "Page ${uiState.currentPage + 1} of ${uiState.totalPageCount} • ${uiState.snapshot.totalEditsCount} edit(s)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (uiState.sourceFile != null) {
                        IconButton(
                            onClick = onUndo,
                            enabled = uiState.canUndo,
                            modifier = Modifier.testTag("editor_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = uiState.canRedo,
                            modifier = Modifier.testTag("editor_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                        }
                        IconButton(
                            onClick = onClearPageEdits,
                            modifier = Modifier.testTag("editor_clear_page_button")
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = "Clear page edits")
                        }
                        FilledTonalButton(
                            onClick = onExportPdf,
                            enabled = !uiState.isExporting,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("editor_save_pdf_button")
                        ) {
                            if (uiState.isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.MARATHI) "सेव्ह" else "Save",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.sourceFile != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PdfEditorContextualInspector(
                        activeMode = uiState.activeMode,
                        selectedText = uiState.selectedText,
                        selectedHighlight = uiState.selectedHighlight,
                        selectedStamp = uiState.selectedStamp,
                        penColorHex = uiState.penColorHex,
                        penWidthPt = uiState.penWidthPt,
                        highlightColorHex = uiState.highlightColorHex,
                        onUpdateText = onUpdateSelectedText,
                        onUpdateTextCommitted = onUpdateSelectedTextCommitted,
                        onUpdateHighlight = onUpdateSelectedHighlight,
                        onUpdateStamp = onUpdateSelectedStamp,
                        onAddStamp = onAddStamp,
                        onSetPenColor = onSetPenColor,
                        onSetPenWidth = onSetPenWidth,
                        onSetHighlightColor = onSetHighlightColor,
                        onDeleteSelected = onDeleteSelected
                    )
                    PdfEditorBottomToolbar(
                        activeMode = uiState.activeMode,
                        onSelectMode = onSelectMode,
                        onAddBlankPage = onAddBlankPage
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Transient Status Banner
            uiState.statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                LaunchedEffect(msg) {
                    delay(3200)
                    onClearStatus()
                }
            }

            // Exported Result Quick Actions Strip
            uiState.exportedFile?.let { outFile ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .testTag("editor_exported_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "PDF तुमच्या लॉगिन व्हॉल्टमध्ये सेव्ह झाले ✓" else "Saved to your login vault ✓",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onPreviewPdf(outFile) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Visibility, contentDescription = "Preview edited PDF", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { saveDeviceLauncher.launch(outFile.name) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Download, contentDescription = "Save to device", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { sharePdf(outFile) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Share, contentDescription = "Share edited PDF", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (uiState.sourceFile == null) {
                // Clean Onboarding Picker State
                PdfEditorEmptyLaunchView(
                    onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                    onCreateBlank = onCreateBlankPdf,
                    onOpenSample = onOpenSamplePdf
                )
            } else {
                // Mode Hint + Page Switcher Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = modeHintText(uiState.activeMode, lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onGoToPage(uiState.currentPage - 1) },
                            enabled = uiState.currentPage > 0,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous page")
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${uiState.currentPage + 1}/${uiState.totalPageCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { onGoToPage(uiState.currentPage + 1) },
                            enabled = uiState.currentPage < uiState.totalPageCount - 1,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next page")
                        }
                    }
                }

                // Live Interactive PDF Page Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF1B1817))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isLoadingPage && uiState.currentPageBitmap == null) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else {
                        InteractivePdfPageCanvas(
                            uiState = uiState,
                            onSelectElement = onSelectElement,
                            onAddTextAt = onAddTextAt,
                            onMoveText = onMoveText,
                            onAddHighlightAt = onAddHighlightAt,
                            onMoveHighlight = onMoveHighlight,
                            onMoveStamp = onMoveStamp,
                            onCommitStroke = onCommitStroke
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractivePdfPageCanvas(
    uiState: PdfTextEditorUiState,
    onSelectElement: (String?, SelectedElementType?) -> Unit,
    onAddTextAt: (Float, Float, Boolean) -> Unit,
    onMoveText: (String, Float, Float) -> Unit,
    onAddHighlightAt: (Float, Float) -> Unit,
    onMoveHighlight: (String, Float, Float) -> Unit,
    onMoveStamp: (String, Float, Float) -> Unit,
    onCommitStroke: (List<NormalizedPoint>) -> Unit
) {
    val activeDrawPoints = remember { mutableStateListOf<NormalizedPoint>() }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val ratio = uiState.pageAspectRatio.coerceIn(0.45f, 1.8f)
        val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else ratio
        val pageModifier = if (containerRatio > ratio) {
            Modifier
                .fillMaxHeight()
                .aspectRatio(ratio)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
        }

        BoxWithConstraints(
            modifier = pageModifier
                .shadow(14.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .testTag("pdf_editor_page_canvas")
        ) {
            val pageWpx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            val pageHpx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
            val a4Scale = pageWpx / 595f

            // 1. Rendered PDF Base Page
            uiState.currentPageBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Editable PDF Page ${uiState.currentPage + 1}",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Tap-to-place / Deselect Layer (active when not in DRAW mode)
            if (uiState.activeMode != EditorToolMode.DRAW) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(uiState.activeMode, pageWpx, pageHpx) {
                            detectTapGestures { offset ->
                                val xN = (offset.x / pageWpx).coerceIn(0.02f, 0.90f)
                                val yN = (offset.y / pageHpx).coerceIn(0.02f, 0.92f)
                                when (uiState.activeMode) {
                                    EditorToolMode.TEXT -> onAddTextAt(xN, yN, false)
                                    EditorToolMode.REPLACE_COVER -> onAddTextAt(xN, yN, true)
                                    EditorToolMode.HIGHLIGHT -> onAddHighlightAt(xN, yN)
                                    else -> onSelectElement(null, null)
                                }
                            }
                        }
                )
            }

            // 3. Highlighter Strips
            uiState.snapshot.highlights
                .filter { it.pageIndex == uiState.currentPage }
                .forEach { hl ->
                    val selected = uiState.selectedElementId == hl.id && uiState.selectedElementType == SelectedElementType.HIGHLIGHT
                    val base = Color(hl.colorHex)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((hl.xNorm * pageWpx).roundToInt(), (hl.yNorm * pageHpx).roundToInt())
                            }
                            .width(with(density) { (hl.widthNorm * pageWpx).toDp() })
                            .height(with(density) { (hl.heightNorm * pageHpx).toDp() })
                            .clip(RoundedCornerShape(3.dp))
                            .background(base.copy(alpha = 0.38f))
                            .then(
                                if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                                else Modifier
                            )
                            .pointerInput(hl.id, pageWpx, pageHpx) {
                                detectTapGestures { onSelectElement(hl.id, SelectedElementType.HIGHLIGHT) }
                            }
                            .pointerInput(hl.id, pageWpx, pageHpx) {
                                detectDragGestures(
                                    onDragStart = { onSelectElement(hl.id, SelectedElementType.HIGHLIGHT) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onMoveHighlight(hl.id, dragAmount.x / pageWpx, dragAmount.y / pageHpx)
                                    }
                                )
                            }
                    )
                }

            // 4. Text Blocks & Whiteout Cover-and-Replace Overlays
            uiState.snapshot.texts
                .filter { it.pageIndex == uiState.currentPage }
                .forEach { item ->
                    val selected = uiState.selectedElementId == item.id && uiState.selectedElementType == SelectedElementType.TEXT
                    val fontFamily = when (item.fontFamily) {
                        EditorFontFamily.SANS -> FontFamily.SansSerif
                        EditorFontFamily.SERIF -> FontFamily.Serif
                        EditorFontFamily.MONO -> FontFamily.Monospace
                    }
                    val scaledSp = with(density) { (item.fontSizeSp * a4Scale).toSp() }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((item.xNorm * pageWpx).roundToInt(), (item.yNorm * pageHpx).roundToInt())
                            }
                            .width(with(density) { (item.widthNorm * pageWpx).toDp() })
                            .clip(RoundedCornerShape(4.dp))
                            .background(item.backgroundColorHex?.let { Color(it) } ?: Color.Transparent)
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        1.5.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(4.dp)
                                    )
                                } else {
                                    Modifier.border(
                                        0.6.dp,
                                        Color(0x443B82F6),
                                        RoundedCornerShape(4.dp)
                                    )
                                }
                            )
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                            .pointerInput(item.id, pageWpx, pageHpx) {
                                detectTapGestures { onSelectElement(item.id, SelectedElementType.TEXT) }
                            }
                            .pointerInput(item.id, pageWpx, pageHpx) {
                                detectDragGestures(
                                    onDragStart = { onSelectElement(item.id, SelectedElementType.TEXT) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onMoveText(item.id, dragAmount.x / pageWpx, dragAmount.y / pageHpx)
                                    }
                                )
                            }
                    ) {
                        Text(
                            text = item.text.ifBlank { " " },
                            color = Color(item.colorHex),
                            fontSize = scaledSp,
                            lineHeight = (scaledSp.value * 1.24f).sp,
                            fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (item.italic) FontStyle.Italic else FontStyle.Normal,
                            fontFamily = fontFamily
                        )
                    }
                }

            // 5. Draggable Vector Stamps
            uiState.snapshot.stamps
                .filter { it.pageIndex == uiState.currentPage }
                .forEach { stamp ->
                    val selected = uiState.selectedElementId == stamp.id && uiState.selectedElementType == SelectedElementType.STAMP
                    val accent = Color(stamp.colorHex)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    ((stamp.xNorm - 0.14f) * pageWpx).roundToInt().coerceAtLeast(0),
                                    ((stamp.yNorm - 0.04f) * pageHpx).roundToInt().coerceAtLeast(0)
                                )
                            }
                            .rotate(-8f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .border(
                                width = if (selected) 2.5.dp else 1.8.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else accent,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .pointerInput(stamp.id, pageWpx, pageHpx) {
                                detectTapGestures { onSelectElement(stamp.id, SelectedElementType.STAMP) }
                            }
                            .pointerInput(stamp.id, pageWpx, pageHpx) {
                                detectDragGestures(
                                    onDragStart = { onSelectElement(stamp.id, SelectedElementType.STAMP) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onMoveStamp(stamp.id, dragAmount.x / pageWpx, dragAmount.y / pageHpx)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stamp.text,
                                color = accent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (13f * stamp.scale).sp
                            )
                            if (stamp.subText.isNotBlank()) {
                                Text(
                                    text = stamp.subText,
                                    color = accent,
                                    fontSize = (8.5f * stamp.scale).sp
                                )
                            }
                        }
                    }
                }

            // 6. Freehand Pen / Signature Strokes Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (uiState.activeMode == EditorToolMode.DRAW) {
                            Modifier.pointerInput(uiState.penColorHex, uiState.penWidthPt, pageWpx, pageHpx) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activeDrawPoints.clear()
                                        activeDrawPoints.add(
                                            NormalizedPoint(
                                                (offset.x / pageWpx).coerceIn(0f, 1f),
                                                (offset.y / pageHpx).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pos = change.position
                                        activeDrawPoints.add(
                                            NormalizedPoint(
                                                (pos.x / pageWpx).coerceIn(0f, 1f),
                                                (pos.y / pageHpx).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDragEnd = {
                                        if (activeDrawPoints.isNotEmpty()) {
                                            onCommitStroke(activeDrawPoints.toList())
                                            activeDrawPoints.clear()
                                        }
                                    },
                                    onDragCancel = { activeDrawPoints.clear() }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val canvasW = size.width
                val canvasH = size.height
                val strokeScale = canvasW / 595f

                // Committed strokes on this page
                uiState.snapshot.strokes
                    .filter { it.pageIndex == uiState.currentPage }
                    .forEach { stroke ->
                        drawNormalizedStroke(
                            points = stroke.points,
                            color = Color(stroke.colorHex),
                            widthPx = stroke.strokeWidthPt * strokeScale,
                            w = canvasW,
                            h = canvasH
                        )
                    }

                // Live active finger stroke
                if (activeDrawPoints.isNotEmpty()) {
                    drawNormalizedStroke(
                        points = activeDrawPoints,
                        color = Color(uiState.penColorHex),
                        widthPx = uiState.penWidthPt * strokeScale,
                        w = canvasW,
                        h = canvasH
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNormalizedStroke(
    points: List<NormalizedPoint>,
    color: Color,
    widthPx: Float,
    w: Float,
    h: Float
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = widthPx / 2f,
            center = androidx.compose.ui.geometry.Offset(points[0].x * w, points[0].y * h)
        )
        return
    }
    val path = Path().apply {
        moveTo(points[0].x * w, points[0].y * h)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            quadraticTo(
                prev.x * w,
                prev.y * h,
                ((prev.x + curr.x) / 2f) * w,
                ((prev.y + curr.y) / 2f) * h
            )
        }
        lineTo(points.last().x * w, points.last().y * h)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
private fun PdfEditorEmptyLaunchView(
    onPickPdf: () -> Unit,
    onCreateBlank: () -> Unit,
    onOpenSample: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LuxuryGlassCard(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            cornerRadius = 26.dp,
            accentTint = MaterialTheme.colorScheme.primary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(glass.glassFillTop),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.CustomPdfLogoIcon(
                        contentDescription = "PDF Logo",
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = if (lang == AppLanguage.MARATHI) "PDF टेक्स्ट एडिटर प्रो" else "PDF Text Editor Pro",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (lang == AppLanguage.MARATHI) {
                        "कोणत्याही PDF वर मजकूर जोडा किंवा बदला (Whiteout), हायलाइट करा, सही करा, स्टॅम्प लावा आणि थेट तुमच्या लॉगिनमध्ये सेव्ह करा."
                    } else {
                        "Add or replace text (Whiteout), highlight lines, draw signatures, stamp pages, add blank pages, and auto-save directly to your customer login."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onPickPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("editor_pick_pdf_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    com.example.ui.components.CustomPdfLogoIcon(modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "फोनमधून PDF निवडा" else "Open PDF from Device",
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = onCreateBlank,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("editor_blank_pdf_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "नवीन कोरे A4 PDF बनवा" else "Create Blank A4 Document",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onOpenSample,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("editor_sample_pdf_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    com.example.ui.components.CustomPdfLogoIcon(modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "सॅम्पल PDF एडिट करून पहा" else "Try with Sample PDF"
                    )
                }
            }
        }
    }
}

private fun modeHintText(mode: EditorToolMode, lang: AppLanguage): String = when (mode) {
    EditorToolMode.TEXT -> if (lang == AppLanguage.MARATHI) "पानावर कुठेही टॅप करून मजकूर जोडा" else "Tap anywhere on the page to add text"
    EditorToolMode.REPLACE_COVER -> if (lang == AppLanguage.MARATHI) "जुन्या मजकुरावर टॅप करून Whiteout + नवीन मजकूर लिहा" else "Tap over old text to whiteout & replace"
    EditorToolMode.HIGHLIGHT -> if (lang == AppLanguage.MARATHI) "ओळीवर टॅप करून हायलाइट टाका" else "Tap any line to drop a highlight strip"
    EditorToolMode.DRAW -> if (lang == AppLanguage.MARATHI) "बोटाने पानावर थेट सही किंवा ड्रॉइंग करा" else "Draw signature or notes directly with finger"
    EditorToolMode.STAMP -> if (lang == AppLanguage.MARATHI) "खालून स्टॅम्प निवडा आणि ड्रॅग करा" else "Pick a stamp below, then drag into place"
    EditorToolMode.SELECT -> if (lang == AppLanguage.MARATHI) "कोणताही बॉक्स टॅप करून बदला किंवा ड्रॅग करा" else "Tap any item to edit or drag to move"
}
