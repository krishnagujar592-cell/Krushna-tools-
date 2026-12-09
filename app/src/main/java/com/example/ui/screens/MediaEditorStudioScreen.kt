package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.AppLanguage
import com.example.model.AudioEditParams
import com.example.model.AudioToolTab
import com.example.model.MediaEditorMode
import com.example.model.PhotoEditParams
import com.example.model.PhotoToolTab
import com.example.model.VideoExportSpeed
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.MediaEditorUiState
import java.io.File

@Composable
fun MediaEditorStudioScreen(
    uiState: MediaEditorUiState,
    onBack: () -> Unit,
    onSelectMode: (MediaEditorMode) -> Unit,
    onLoadPhotoUri: (android.net.Uri) -> Unit,
    onLoadSamplePhoto: () -> Unit,
    onSelectPhotoTab: (PhotoToolTab) -> Unit,
    onUpdatePhotoParams: (Boolean, Long, (PhotoEditParams) -> PhotoEditParams) -> Unit,
    onRotatePhoto90: (Boolean) -> Unit,
    onFlipPhotoH: () -> Unit,
    onFlipPhotoV: () -> Unit,
    onAddDrawStroke: (List<Pair<Float, Float>>) -> Unit,
    onSetBrushColor: (Int) -> Unit,
    onSetBrushWidth: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onUndoPhoto: () -> Unit,
    onResetPhoto: () -> Unit,
    onExportPhoto: () -> Unit,
    onExportPhotoAsPdf: () -> Unit,
    onLoadVideoUri: (android.net.Uri) -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onSetMuteVideoAudio: (Boolean) -> Unit,
    onRotateVideo90: () -> Unit,
    onSetVideoSpeed: (VideoExportSpeed) -> Unit,
    onExportVideo: () -> Unit,
    onExtractAudio: () -> Unit,
    onCaptureFrame: (Long) -> Unit,
    onSaveCapturedFrame: () -> Unit,
    onEditCapturedFrameInPhotoEditor: () -> Unit,
    onOpenExtractedAudioInEditor: () -> Unit,
    onLoadAudioUri: (android.net.Uri) -> Unit,
    onLoadSecondMergeAudioUri: (android.net.Uri) -> Unit,
    onClearSecondMergeAudio: () -> Unit,
    onLoadSampleAudio: () -> Unit,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onSelectAudioTab: (AudioToolTab) -> Unit,
    onUpdateAudioParams: ((AudioEditParams) -> AudioEditParams) -> Unit,
    onUpdateAudioTrimRange: (Long, Long) -> Unit,
    onResetAudio: () -> Unit,
    onExportAudio: () -> Unit,
    onSaveLastExportToGallery: () -> Unit,
    onClearStatus: () -> Unit,
    onPreviewPdf: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMr = LocalAppLanguage.current == AppLanguage.MARATHI
    val glass = LocalGlassTokens.current

    // Zero-permission Android Photo Picker & SAF OpenDocument for Audio (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onLoadPhotoUri(uri)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onLoadVideoUri(uri)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onLoadAudioUri(uri)
    }
    val mergeAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onLoadSecondMergeAudioUri(uri)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Top Studio Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("media_editor_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMr) "फोटो, व्हिडिओ व ऑडिओ एडिटर" else "Photo, Video & Audio Pro",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isMr) "सर्व ऑफलाइन HD मीडिया टूल्स" else "All-in-One Offline HD Media Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. iOS 26 Segmented Glass Toggle: Photo | Video | Audio
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = glass.glassFillBottom,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SegmentedMediaModeButton(
                    selected = uiState.mode == MediaEditorMode.PHOTO,
                    icon = Icons.Filled.PhotoCamera,
                    label = if (isMr) "फोटो" else "Photo",
                    onClick = { onSelectMode(MediaEditorMode.PHOTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_mode_photo")
                )
                SegmentedMediaModeButton(
                    selected = uiState.mode == MediaEditorMode.VIDEO,
                    icon = Icons.Filled.MovieCreation,
                    label = if (isMr) "व्हिडिओ" else "Video",
                    onClick = { onSelectMode(MediaEditorMode.VIDEO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_mode_video")
                )
                SegmentedMediaModeButton(
                    selected = uiState.mode == MediaEditorMode.AUDIO,
                    icon = Icons.Filled.GraphicEq,
                    label = if (isMr) "ऑडिओ" else "Audio",
                    onClick = { onSelectMode(MediaEditorMode.AUDIO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_mode_audio")
                )
            }
        }

        // 3. Processing Indicator Strip
        AnimatedVisibility(visible = uiState.isProcessing) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = uiState.processingLabel.ifBlank { if (isMr) "प्रक्रिया सुरू आहे…" else "Processing…" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 4. Status / Error Banner
        val banner = uiState.statusMessage
        AnimatedVisibility(visible = !banner.isNullOrBlank()) {
            if (!banner.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearStatus, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Active Editor Workspace
        when (uiState.mode) {
            MediaEditorMode.PHOTO -> {
                PhotoEditorTabContent(
                    uiState = uiState,
                    onPickPhoto = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onLoadSamplePhoto = onLoadSamplePhoto,
                    onSelectToolTab = onSelectPhotoTab,
                    onUpdateParams = onUpdatePhotoParams,
                    onRotate90 = onRotatePhoto90,
                    onFlipH = onFlipPhotoH,
                    onFlipV = onFlipPhotoV,
                    onAddDrawStroke = onAddDrawStroke,
                    onSetBrushColor = onSetBrushColor,
                    onSetBrushWidth = onSetBrushWidth,
                    onUndoStroke = onUndoStroke,
                    onClearStrokes = onClearStrokes,
                    onUndo = onUndoPhoto,
                    onReset = onResetPhoto,
                    onExportPhoto = onExportPhoto,
                    onExportPhotoAsPdf = onExportPhotoAsPdf,
                    onSaveLastExportToGallery = onSaveLastExportToGallery,
                    onShareFile = { file, mime -> shareMediaFile(context, file, mime) },
                    onPreviewPdf = onPreviewPdf,
                    modifier = Modifier.weight(1f)
                )
            }
            MediaEditorMode.VIDEO -> {
                VideoEditorTabContent(
                    uiState = uiState,
                    onPickVideo = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onUpdateTrimRange = onUpdateTrimRange,
                    onSetMuteAudio = onSetMuteVideoAudio,
                    onRotateVideo90 = onRotateVideo90,
                    onSetVideoSpeed = onSetVideoSpeed,
                    onExportVideo = onExportVideo,
                    onExtractAudio = onExtractAudio,
                    onCaptureFrame = onCaptureFrame,
                    onSaveCapturedFrame = onSaveCapturedFrame,
                    onEditCapturedFrameInPhotoEditor = onEditCapturedFrameInPhotoEditor,
                    onEditExtractedAudioInAudioEditor = onOpenExtractedAudioInEditor,
                    onSaveLastExportToGallery = onSaveLastExportToGallery,
                    onShareFile = { file, mime -> shareMediaFile(context, file, mime) },
                    modifier = Modifier.weight(1f)
                )
            }
            MediaEditorMode.AUDIO -> {
                AudioEditorTabContent(
                    uiState = uiState,
                    onPickAudio = { audioPicker.launch(arrayOf("audio/*")) },
                    onPickSecondMergeAudio = { mergeAudioPicker.launch(arrayOf("audio/*")) },
                    onClearSecondMergeAudio = onClearSecondMergeAudio,
                    onLoadSampleAudio = onLoadSampleAudio,
                    onStartVoiceRecording = onStartVoiceRecording,
                    onStopVoiceRecording = onStopVoiceRecording,
                    onSelectAudioTab = onSelectAudioTab,
                    onUpdateAudioParams = onUpdateAudioParams,
                    onUpdateTrimRange = onUpdateAudioTrimRange,
                    onResetAudio = onResetAudio,
                    onExportAudio = onExportAudio,
                    onSaveLastExportToGallery = onSaveLastExportToGallery,
                    onShareFile = { file, mime -> shareMediaFile(context, file, mime) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SegmentedMediaModeButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(glass.primaryGradient) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) glass.fabContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) glass.fabContentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun shareMediaFile(context: Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }
}
