package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.PhotoCropAspect
import com.example.model.PhotoEditParams
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFrameStyle
import com.example.model.PhotoToolTab
import com.example.model.TextVerticalPosition
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.MediaEditorUiState
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

private val StudioSwatchColors = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF141214),
    Color(0xFFD49A6A),
    Color(0xFFE11D48),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF3B82F6),
    Color(0xFFA855F7)
)

@Composable
fun PhotoEditorTabContent(
    uiState: MediaEditorUiState,
    onPickPhoto: () -> Unit,
    onLoadSamplePhoto: () -> Unit,
    onSelectToolTab: (PhotoToolTab) -> Unit,
    onUpdateParams: (Boolean, Long, (PhotoEditParams) -> PhotoEditParams) -> Unit,
    onRotate90: (Boolean) -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onAddDrawStroke: (List<Pair<Float, Float>>) -> Unit,
    onSetBrushColor: (Int) -> Unit,
    onSetBrushWidth: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onExportPhoto: () -> Unit,
    onExportPhotoAsPdf: () -> Unit,
    onSaveLastExportToGallery: () -> Unit,
    onShareFile: (File, String) -> Unit,
    onPreviewPdf: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isMr = lang == AppLanguage.MARATHI
    val glass = LocalGlassTokens.current
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val previewBmp = uiState.previewPhotoBitmap
        if (previewBmp == null) {
            // Empty state: Pick Photo or Try Sample
            PhotoEditorEmptyHero(
                isMr = isMr,
                onPickPhoto = onPickPhoto,
                onLoadSamplePhoto = onLoadSamplePhoto
            )
        } else {
            // 1. Top Quick Action Strip (Pick New, Undo, Reset, Save HD, PDF)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("photo_change_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "नवीन फोटो" else "Change", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = uiState.photoUndoStack.isNotEmpty(),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("photo_undo_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "मागे" else "Undo", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("photo_reset_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "रीसेट" else "Reset", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    Button(
                        onClick = onExportPhoto,
                        enabled = !uiState.isProcessing,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("photo_save_hd_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "गॅलरीत सेव्ह" else "Save HD", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onExportPhotoAsPdf,
                        enabled = !uiState.isProcessing,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("photo_to_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PDF", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 2. Live Interactive Photo Preview Canvas (with Finger Brush Drawing when DRAW tab active)
            InteractivePhotoPreviewCard(
                bitmap = previewBmp,
                isDrawMode = uiState.activePhotoTab == PhotoToolTab.DRAW,
                brushColor = Color(uiState.drawBrushColorArgb),
                brushWidthFactor = uiState.drawBrushWidthFactor,
                onCommitStroke = onAddDrawStroke,
                isMr = isMr
            )

            // 3. Tool Category Switcher Strip (Filters, Adjust, Crop & Turn, Text, Draw, Frames)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(PhotoToolTab.entries) { tab ->
                    val selected = uiState.activePhotoTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectToolTab(tab) },
                        label = {
                            Text(
                                text = if (isMr) tab.labelMr else tab.labelEn,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = photoTabIcon(tab),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photo_tab_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.glassFillBottom,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // 4. Active Tool Controls Card
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (uiState.activePhotoTab) {
                        PhotoToolTab.FILTERS -> {
                            PhotoFiltersPanel(
                                selected = uiState.photoParams.filter,
                                isMr = isMr,
                                onSelect = { preset ->
                                    onUpdateParams(true, 0L) { it.copy(filter = preset) }
                                }
                            )
                        }
                        PhotoToolTab.ADJUST -> {
                            PhotoAdjustPanel(
                                params = uiState.photoParams,
                                isMr = isMr,
                                onUpdateParams = onUpdateParams
                            )
                        }
                        PhotoToolTab.CROP_ROTATE -> {
                            PhotoCropRotatePanel(
                                params = uiState.photoParams,
                                isMr = isMr,
                                onSelectAspect = { aspect ->
                                    onUpdateParams(true, 0L) { it.copy(cropAspect = aspect) }
                                },
                                onRotate90 = onRotate90,
                                onFlipH = onFlipH,
                                onFlipV = onFlipV
                            )
                        }
                        PhotoToolTab.TEXT -> {
                            PhotoTextPanel(
                                params = uiState.photoParams,
                                isMr = isMr,
                                onUpdateParams = onUpdateParams
                            )
                        }
                        PhotoToolTab.DRAW -> {
                            PhotoDrawPanel(
                                strokeCount = uiState.photoParams.strokes.size,
                                brushColorArgb = uiState.drawBrushColorArgb,
                                brushWidthFactor = uiState.drawBrushWidthFactor,
                                isMr = isMr,
                                onSetColor = onSetBrushColor,
                                onSetWidth = onSetBrushWidth,
                                onUndoStroke = onUndoStroke,
                                onClearStrokes = onClearStrokes
                            )
                        }
                        PhotoToolTab.FRAME -> {
                            PhotoFramePanel(
                                selected = uiState.photoParams.frameStyle,
                                isMr = isMr,
                                onSelect = { style ->
                                    onUpdateParams(true, 0L) { it.copy(frameStyle = style) }
                                }
                            )
                        }
                    }
                }
            }

            // 5. Exported File Action Card (Save to Gallery / Share / Open PDF)
            val exported = uiState.lastExport
            if (exported != null && (exported.mimeType.startsWith("image/") || exported.mimeType == "application/pdf")) {
                ExportResultGlassCard(
                    file = exported.file,
                    mimeType = exported.mimeType,
                    savedToGallery = exported.savedToGallery,
                    isMr = isMr,
                    onSaveGallery = onSaveLastExportToGallery,
                    onShare = { onShareFile(exported.file, exported.mimeType) },
                    onOpenPdf = if (exported.mimeType == "application/pdf") {
                        { onPreviewPdf(exported.file) }
                    } else null
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhotoEditorEmptyHero(
    isMr: Boolean,
    onPickPhoto: () -> Unit,
    onLoadSamplePhoto: () -> Unit
) {
    val glass = LocalGlassTokens.current
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentTint = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(glass.primaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoFixHigh,
                    contentDescription = null,
                    tint = glass.fabContentColor,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = if (isMr) "फोटो एडिटर प्रो (Photo Editor Pro)" else "Photo Editor Pro",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMr) {
                    "१० आयफोन फिल्टर्स, ब्राइटनेस-कॉन्ट्रास्ट, क्रॉप, रोटेट, टेक्स्ट, ब्रश ड्रॉइंग, फ्रेम्स आणि झटपट HD सेव्ह किंवा PDF!"
                } else {
                    "10 Studio & iPhone filters, precision color adjust, aspect crop, rotate/flip, text captions, freehand brush, frames & instant HD or PDF export."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("photo_pick_gallery_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "गॅलरीतून फोटो निवडा" else "Pick Photo from Gallery",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onLoadSamplePhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("photo_load_sample_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.PhotoFilter, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "सॅम्पल फोटोवर सर्व टूल्स वापरा" else "Try All Tools on Sample Photo",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun InteractivePhotoPreviewCard(
    bitmap: Bitmap,
    isDrawMode: Boolean,
    brushColor: Color,
    brushWidthFactor: Float,
    onCommitStroke: (List<Pair<Float, Float>>) -> Unit,
    isMr: Boolean
) {
    val livePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .background(Color(0xFF100E10)),
                contentAlignment = Alignment.Center
            ) {
                val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val bmpRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                val boxRatio = boxW / boxH
                val drawnW: Float
                val drawnH: Float
                if (bmpRatio > boxRatio) {
                    drawnW = boxW
                    drawnH = boxW / bmpRatio
                } else {
                    drawnH = boxH
                    drawnW = boxH * bmpRatio
                }
                val offsetX = (boxW - drawnW) / 2f
                val offsetY = (boxH - drawnH) / 2f

                val drawMod = if (isDrawMode) {
                    Modifier.pointerInput(bitmap.width, bitmap.height, brushColor, brushWidthFactor) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                livePoints.clear()
                                val nx = ((pos.x - offsetX) / drawnW).coerceIn(0f, 1f)
                                val ny = ((pos.y - offsetY) / drawnH).coerceIn(0f, 1f)
                                livePoints.add(nx to ny)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = change.position
                                val nx = ((pos.x - offsetX) / drawnW).coerceIn(0f, 1f)
                                val ny = ((pos.y - offsetY) / drawnH).coerceIn(0f, 1f)
                                livePoints.add(nx to ny)
                            },
                            onDragEnd = {
                                if (livePoints.size >= 2) {
                                    onCommitStroke(livePoints.toList())
                                }
                                livePoints.clear()
                            },
                            onDragCancel = { livePoints.clear() }
                        )
                    }
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(drawMod),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = if (isMr) "एडिट केलेला फोटो" else "Edited photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isDrawMode && livePoints.size >= 2) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val path = Path()
                            val first = livePoints.first()
                            path.moveTo(offsetX + first.first * drawnW, offsetY + first.second * drawnH)
                            for (i in 1 until livePoints.size) {
                                val pt = livePoints[i]
                                path.lineTo(offsetX + pt.first * drawnW, offsetY + pt.second * drawnH)
                            }
                            drawPath(
                                path = path,
                                color = brushColor,
                                style = Stroke(
                                    width = (min(drawnW, drawnH) * brushWidthFactor).coerceAtLeast(4f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                // Dimensions pill overlay
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f)
                ) {
                    Text(
                        text = if (isDrawMode) {
                            if (isMr) "बोटाने ड्रॉ करा" else "Draw on photo"
                        } else {
                            "${bitmap.width}×${bitmap.height}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoFiltersPanel(
    selected: PhotoFilterPreset,
    isMr: Boolean,
    onSelect: (PhotoFilterPreset) -> Unit
) {
    Text(
        text = if (isMr) "१० स्टुडिओ आणि आयफोन फिल्टर्स" else "10 Studio & iPhone Filters",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PhotoFilterPreset.entries) { preset ->
            val isSel = preset == selected
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(preset) }
                    .testTag("photo_filter_${preset.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(
                    width = if (isSel) 1.5.dp else 0.8.dp,
                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(filterSwatchColor(preset))
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                    Text(
                        text = if (isMr) preset.labelMr else preset.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoAdjustPanel(
    params: PhotoEditParams,
    isMr: Boolean,
    onUpdateParams: (Boolean, Long, (PhotoEditParams) -> PhotoEditParams) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isMr) "रंग आणि प्रकाश अ‍ॅडजस्टमेंट" else "Color & Light Adjustments",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        TextButton(
            onClick = {
                onUpdateParams(true, 0L) {
                    it.copy(brightness = 0f, contrast = 1f, saturation = 1f, warmth = 0f, vignette = 0f)
                }
            }
        ) {
            Text(if (isMr) "रीसेट" else "Reset")
        }
    }

    PhotoLabeledSlider(
        label = if (isMr) "ब्राइटनेस (Brightness)" else "Brightness",
        valueText = "${params.brightness.roundToInt()}",
        value = params.brightness,
        range = -80f..80f,
        onValueChange = { v -> onUpdateParams(false, 40L) { it.copy(brightness = v) } }
    )
    PhotoLabeledSlider(
        label = if (isMr) "कॉन्ट्रास्ट (Contrast)" else "Contrast",
        valueText = "${(params.contrast * 100).roundToInt()}%",
        value = params.contrast,
        range = 0.5f..1.8f,
        onValueChange = { v -> onUpdateParams(false, 40L) { it.copy(contrast = v) } }
    )
    PhotoLabeledSlider(
        label = if (isMr) "सॅच्युरेशन (Saturation)" else "Saturation",
        valueText = "${(params.saturation * 100).roundToInt()}%",
        value = params.saturation,
        range = 0f..2.0f,
        onValueChange = { v -> onUpdateParams(false, 40L) { it.copy(saturation = v) } }
    )
    PhotoLabeledSlider(
        label = if (isMr) "वॉर्मथ (Warmth)" else "Warmth",
        valueText = "${params.warmth.roundToInt()}",
        value = params.warmth,
        range = -40f..40f,
        onValueChange = { v -> onUpdateParams(false, 40L) { it.copy(warmth = v) } }
    )
    PhotoLabeledSlider(
        label = if (isMr) "व्हिग्नेट (Vignette)" else "Vignette",
        valueText = "${(params.vignette * 100).roundToInt()}%",
        value = params.vignette,
        range = 0f..1f,
        onValueChange = { v -> onUpdateParams(false, 40L) { it.copy(vignette = v) } }
    )
}

@Composable
private fun PhotoLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun PhotoCropRotatePanel(
    params: PhotoEditParams,
    isMr: Boolean,
    onSelectAspect: (PhotoCropAspect) -> Unit,
    onRotate90: (Boolean) -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit
) {
    Text(
        text = if (isMr) "क्रॉप साईझ (Aspect Ratio)" else "Crop Aspect Ratio",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PhotoCropAspect.entries) { aspect ->
            FilterChip(
                selected = params.cropAspect == aspect,
                onClick = { onSelectAspect(aspect) },
                label = { Text(aspect.label) },
                shape = RoundedCornerShape(12.dp)
            )
        }
    }

    Text(
        text = if (isMr) "रोटेट आणि फ्लिप (${params.rotationDegrees}°)" else "Rotate & Flip (${params.rotationDegrees}°)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { onRotate90(false) },
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 6.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate Left", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("-90°", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = { onRotate90(true) },
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 6.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate Right", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("+90°", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = onFlipH,
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 6.dp)
        ) {
            Icon(Icons.Filled.Flip, contentDescription = "Flip Horizontal", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Flip H", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = onFlipV,
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 6.dp)
        ) {
            Text("Flip V", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PhotoTextPanel(
    params: PhotoEditParams,
    isMr: Boolean,
    onUpdateParams: (Boolean, Long, (PhotoEditParams) -> PhotoEditParams) -> Unit
) {
    OutlinedTextField(
        value = params.overlayText,
        onValueChange = { txt -> onUpdateParams(false, 90L) { it.copy(overlayText = txt) } },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_overlay_text_input"),
        label = { Text(if (isMr) "फोटोवरील मजकूर / वॉटरमार्क" else "Photo Caption / Watermark") },
        placeholder = { Text(if (isMr) "येथे नाव किंवा मजकूर लिहा…" else "Type caption or watermark…") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp)
    )

    // Color swatches
    ColorSwatchRow(
        selectedColorArgb = params.overlayTextColorArgb,
        onSelectColor = { c -> onUpdateParams(true, 0L) { it.copy(overlayTextColorArgb = c) } }
    )

    // Position selector
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextVerticalPosition.entries.forEach { pos ->
            FilterChip(
                selected = params.overlayTextPosition == pos,
                onClick = { onUpdateParams(true, 0L) { it.copy(overlayTextPosition = pos) } },
                label = { Text(if (isMr) pos.labelMr else pos.labelEn) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    PhotoLabeledSlider(
        label = if (isMr) "अक्षरांचा आकार (Size)" else "Text Size",
        valueText = "${params.overlayTextSizeSp.roundToInt()}sp",
        value = params.overlayTextSizeSp,
        range = 18f..72f,
        onValueChange = { s -> onUpdateParams(false, 50L) { it.copy(overlayTextSizeSp = s) } }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isMr) "मजकूरामागे ग्लास पट्टी (Pill Background)" else "Dark Glass Pill Behind Text",
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(
            checked = params.overlayTextBgPill,
            onCheckedChange = { checked -> onUpdateParams(true, 0L) { it.copy(overlayTextBgPill = checked) } }
        )
    }
}

@Composable
private fun PhotoDrawPanel(
    strokeCount: Int,
    brushColorArgb: Int,
    brushWidthFactor: Float,
    isMr: Boolean,
    onSetColor: (Int) -> Unit,
    onSetWidth: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit
) {
    Text(
        text = if (isMr) "फोटोवर थेट बोटाने ड्रॉ करा ($strokeCount स्ट्रोक्स)" else "Draw directly on the photo above ($strokeCount strokes)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    ColorSwatchRow(selectedColorArgb = brushColorArgb, onSelectColor = onSetColor)
    PhotoLabeledSlider(
        label = if (isMr) "ब्रश जाडी (Brush Size)" else "Brush Size",
        valueText = "${(brushWidthFactor * 1000).roundToInt()}",
        value = brushWidthFactor,
        range = 0.005f..0.036f,
        onValueChange = onSetWidth
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onUndoStroke,
            enabled = strokeCount > 0,
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isMr) "शेवटचा मिटवा" else "Undo Stroke")
        }
        OutlinedButton(
            onClick = onClearStrokes,
            enabled = strokeCount > 0,
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isMr) "सर्व साफ करा" else "Clear All")
        }
    }
}

@Composable
private fun PhotoFramePanel(
    selected: PhotoFrameStyle,
    isMr: Boolean,
    onSelect: (PhotoFrameStyle) -> Unit
) {
    Text(
        text = if (isMr) "स्टुडिओ फोटो फ्रेम्स" else "Studio Photo Frames",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PhotoFrameStyle.entries) { style ->
            FilterChip(
                selected = selected == style,
                onClick = { onSelect(style) },
                label = { Text(if (isMr) style.labelMr else style.labelEn) },
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColorArgb: Int,
    onSelectColor: (Int) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(StudioSwatchColors) { color ->
            val argb = color.toArgb()
            val selected = argb == selectedColorArgb
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelectColor(argb) }
            )
        }
    }
}

@Composable
fun ExportResultGlassCard(
    file: File,
    mimeType: String,
    savedToGallery: Boolean,
    isMr: Boolean,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
    onOpenPdf: (() -> Unit)? = null
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        accentTint = Color(0xFF10B981)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val kb = (file.length() / 1024L).coerceAtLeast(1L)
                    val sizeText = if (kb >= 1024L) "%.1f MB".format(kb / 1024f) else "$kb KB"
                    Text(
                        text = if (savedToGallery) {
                            if (isMr) "गॅलरीत सेव्ह झाले • $sizeText" else "Saved to Gallery • $sizeText"
                        } else {
                            if (isMr) "एक्सपोर्ट तयार • $sizeText" else "Ready to Share • $sizeText"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!savedToGallery && mimeType != "application/pdf") {
                    OutlinedButton(
                        onClick = onSaveGallery,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "गॅलरीत सेव्ह" else "Save")
                    }
                }
                if (onOpenPdf != null) {
                    OutlinedButton(
                        onClick = onOpenPdf,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "PDF पहा" else "View PDF")
                    }
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isMr) "शेअर करा" else "Share")
                }
            }
        }
    }
}

private fun photoTabIcon(tab: PhotoToolTab): ImageVector = when (tab) {
    PhotoToolTab.FILTERS -> Icons.Filled.FilterVintage
    PhotoToolTab.ADJUST -> Icons.Filled.Tune
    PhotoToolTab.CROP_ROTATE -> Icons.Filled.Crop
    PhotoToolTab.TEXT -> Icons.Filled.TextFields
    PhotoToolTab.DRAW -> Icons.Filled.Brush
    PhotoToolTab.FRAME -> Icons.Filled.PhotoFilter
}

private fun filterSwatchColor(preset: PhotoFilterPreset): Color = when (preset) {
    PhotoFilterPreset.ORIGINAL -> Color(0xFF94A3B8)
    PhotoFilterPreset.IPHONE_VIVID -> Color(0xFF0EA5E9)
    PhotoFilterPreset.MOCHA_LUXE -> Color(0xFFA47764)
    PhotoFilterPreset.NOIR_BW -> Color(0xFF27272A)
    PhotoFilterPreset.WARM_SUNSET -> Color(0xFFEA580C)
    PhotoFilterPreset.COOL_NORDIC -> Color(0xFF38BDF8)
    PhotoFilterPreset.CINEMA_TEAL -> Color(0xFF0D9488)
    PhotoFilterPreset.VINTAGE_SEPIA -> Color(0xFF92400E)
    PhotoFilterPreset.HDR_POP -> Color(0xFFEC4899)
    PhotoFilterPreset.MATTE_FADE -> Color(0xFF78716C)
}
