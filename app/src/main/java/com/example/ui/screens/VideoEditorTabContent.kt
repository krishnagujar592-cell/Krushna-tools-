package com.example.ui.screens

import android.media.MediaPlayer
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.VideoEditorEngine
import com.example.model.AppLanguage
import com.example.model.VideoExportSpeed
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.MediaEditorUiState
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoEditorTabContent(
    uiState: MediaEditorUiState,
    onPickVideo: () -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onSetMuteAudio: (Boolean) -> Unit,
    onRotateVideo90: () -> Unit,
    onSetVideoSpeed: (VideoExportSpeed) -> Unit,
    onExportVideo: () -> Unit,
    onExtractAudio: () -> Unit,
    onCaptureFrame: (Long) -> Unit,
    onSaveCapturedFrame: () -> Unit,
    onEditCapturedFrameInPhotoEditor: () -> Unit,
    onEditExtractedAudioInAudioEditor: () -> Unit = {},
    onSaveLastExportToGallery: () -> Unit,
    onShareFile: (File, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isMr = LocalAppLanguage.current == AppLanguage.MARATHI
    val glass = LocalGlassTokens.current
    val scroll = rememberScrollState()
    val video = uiState.selectedVideo

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (video == null) {
            VideoEditorEmptyHero(isMr = isMr, onPickVideo = onPickVideo)
        } else {
            var isPlaying by remember(video.uri) { mutableStateOf(false) }
            var currentPosMs by remember(video.uri) { mutableLongStateOf(0L) }
            var videoViewRef by remember(video.uri) { mutableStateOf<VideoView?>(null) }
            var mediaPlayerRef by remember(video.uri) { mutableStateOf<MediaPlayer?>(null) }

            // Apply live mute & playback speed preview on MediaPlayer
            LaunchedEffect(mediaPlayerRef, uiState.muteVideoAudio, uiState.videoSpeed) {
                val mp = mediaPlayerRef ?: return@LaunchedEffect
                runCatching {
                    val vol = if (uiState.muteVideoAudio) 0f else 1f
                    mp.setVolume(vol, vol)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching {
                        val wasPlaying = mp.isPlaying
                        mp.playbackParams = mp.playbackParams.setSpeed(uiState.videoSpeed.multiplier)
                        if (!wasPlaying && mp.isPlaying) {
                            mp.pause()
                        }
                    }
                }
            }

            // Track playhead & loop inside trim range
            LaunchedEffect(video.uri, isPlaying, uiState.trimStartMs, uiState.trimEndMs) {
                while (isPlaying) {
                    val vv = videoViewRef
                    if (vv != null) {
                        val pos = vv.currentPosition.toLong().coerceAtLeast(0L)
                        currentPosMs = pos
                        if (pos >= uiState.trimEndMs && uiState.trimEndMs > uiState.trimStartMs) {
                            vv.seekTo(uiState.trimStartMs.toInt())
                        }
                    }
                    delay(200L)
                }
            }

            DisposableEffect(video.uri) {
                onDispose {
                    runCatching { videoViewRef?.stopPlayback() }
                }
            }

            // 1. Top Clip Header & Change Video Button
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideoFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sizeMb = if (video.sizeBytes > 0) " • %.1f MB".format(video.sizeBytes / (1024f * 1024f)) else ""
                        Text(
                            text = "${video.width}×${video.height} • ${VideoEditorEngine.formatDurationMs(video.durationMs)}$sizeMb",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onPickVideo,
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("video_change_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Text(if (isMr) "बदला" else "Change", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 2. Live Video Preview Player
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(video.uri)
                                setOnPreparedListener { mp ->
                                    mediaPlayerRef = mp
                                    mp.isLooping = true
                                    val vol = if (uiState.muteVideoAudio) 0f else 1f
                                    runCatching { mp.setVolume(vol, vol) }
                                    seekTo(uiState.trimStartMs.toInt().coerceAtLeast(1))
                                }
                                setOnCompletionListener {
                                    isPlaying = false
                                }
                                videoViewRef = this
                            }
                        },
                        update = { vv ->
                            videoViewRef = vv
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = uiState.extraRotationDegrees.toFloat()
                            }
                    )

                    // Center Play/Pause Glass Circle
                    IconButton(
                        onClick = {
                            val vv = videoViewRef ?: return@IconButton
                            if (vv.isPlaying) {
                                vv.pause()
                                isPlaying = false
                            } else {
                                if (vv.currentPosition < uiState.trimStartMs || vv.currentPosition >= uiState.trimEndMs) {
                                    vv.seekTo(uiState.trimStartMs.toInt())
                                }
                                vv.start()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("video_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Live timestamp pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "${VideoEditorEngine.formatDurationMs(currentPosMs)} / ${VideoEditorEngine.formatDurationMs(video.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 3. Trim / Cut Range Panel
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.ContentCut, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isMr) "व्हिडिओ कट / ट्रिम (Trim)" else "Trim & Cut Range",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val clipLen = (uiState.trimEndMs - uiState.trimStartMs).coerceAtLeast(0L)
                        Text(
                            text = "${VideoEditorEngine.formatDurationMs(uiState.trimStartMs)} – ${VideoEditorEngine.formatDurationMs(uiState.trimEndMs)} (${VideoEditorEngine.formatDurationMs(clipLen)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val totalFloat = video.durationMs.toFloat().coerceAtLeast(1000f)
                    RangeSlider(
                        value = uiState.trimStartMs.toFloat().coerceIn(0f, totalFloat)..uiState.trimEndMs.toFloat().coerceIn(0f, totalFloat),
                        onValueChange = { range ->
                            onUpdateTrimRange(range.start.toLong(), range.endInclusive.toLong())
                            runCatching { videoViewRef?.seekTo(range.start.toInt()) }
                            currentPosMs = range.start.toLong()
                        },
                        valueRange = 0f..totalFloat,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // 4. Speed Control (0.5x .. 2.0x) + Mute + Rotate 90°
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isMr) "व्हिडिओ स्पीड (Slow-Mo / Fast)" else "Playback Speed (Slow-Mo / Fast)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VideoExportSpeed.entries) { spd ->
                            val selected = uiState.videoSpeed == spd
                            FilterChip(
                                selected = selected,
                                onClick = { onSetVideoSpeed(spd) },
                                label = { Text(spd.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.glassFillBottom,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    if (uiState.videoSpeed != VideoExportSpeed.NORMAL) {
                        Text(
                            text = if (isMr) {
                                "टीप: ${uiState.videoSpeed.label} स्पीडवर स्मूद MP4 साठी ऑडिओ ऑटो-म्यूट होईल."
                            } else {
                                "Note: Changing speed to ${uiState.videoSpeed.label} exports smooth re-timed video without audio track."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Mute Audio & Rotate 90° Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.muteVideoAudio) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isMr) "ऑडिओ बंद करा (Mute)" else "Mute Audio",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = uiState.muteVideoAudio,
                            onCheckedChange = onSetMuteAudio
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isMr) "व्हिडिओ रोटेट करा (+${uiState.extraRotationDegrees}°)" else "Rotate Video (+${uiState.extraRotationDegrees}°)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedButton(
                            onClick = onRotateVideo90,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("+90°")
                        }
                    }
                }
            }

            // 5. Primary Export MP4 + Extract Audio + Capture HD Frame Actions
            Button(
                onClick = onExportVideo,
                enabled = !uiState.isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("video_export_mp4_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "एडिट केलेला व्हिडिओ सेव्ह करा (MP4)" else "Export Edited MP4 to Gallery",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExtractAudio,
                    enabled = !uiState.isProcessing && video.hasAudio,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("video_extract_audio_btn"),
                    shape = RoundedCornerShape(15.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isMr) "ऑडिओ काढा" else "Extract Audio",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        val pos = videoViewRef?.currentPosition?.toLong()?.takeIf { it > 0L } ?: uiState.trimStartMs
                        onCaptureFrame(pos)
                    },
                    enabled = !uiState.isProcessing,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("video_capture_frame_btn"),
                    shape = RoundedCornerShape(15.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isMr) "फोटो कॅप्चर" else "Capture Frame",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 6. Captured HD Frame Preview -> 1-Tap Jump to Photo Editor!
            val captured = uiState.capturedFrameBitmap
            if (captured != null) {
                val bmp = remember(captured) { captured.asImageBitmap() }
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    accentTint = MaterialTheme.colorScheme.secondary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isMr) {
                                "कॅप्चर केलेला HD फोटो (${VideoEditorEngine.formatDurationMs(uiState.capturedFrameTimeMs)})"
                            } else {
                                "Captured HD Frame (${VideoEditorEngine.formatDurationMs(uiState.capturedFrameTimeMs)})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Image(
                            bitmap = bmp,
                            contentDescription = "Captured video frame",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSaveCapturedFrame,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isMr) "सेव्ह करा" else "Save Photo")
                            }
                            Button(
                                onClick = onEditCapturedFrameInPhotoEditor,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isMr) "फोटो एडिट करा" else "Edit Photo")
                            }
                        }
                    }
                }
            }

            // 7. Exported MP4 / M4A Result Card
            val exported = uiState.lastExport
            if (exported != null && (exported.mimeType.startsWith("video/") || exported.mimeType.startsWith("audio/"))) {
                ExportResultGlassCard(
                    file = exported.file,
                    mimeType = exported.mimeType,
                    savedToGallery = exported.savedToGallery,
                    isMr = isMr,
                    onSaveGallery = onSaveLastExportToGallery,
                    onShare = { onShareFile(exported.file, exported.mimeType) }
                )
                if (exported.mimeType.startsWith("audio/")) {
                    OutlinedButton(
                        onClick = onEditExtractedAudioInAudioEditor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isMr) "हा ऑडिओ Audio Editor मध्ये एडिट करा" else "Edit Extracted Audio in Audio Studio")
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun VideoEditorEmptyHero(
    isMr: Boolean,
    onPickVideo: () -> Unit
) {
    val glass = LocalGlassTokens.current
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentTint = MaterialTheme.colorScheme.secondary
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
                    imageVector = Icons.Filled.MovieCreation,
                    contentDescription = null,
                    tint = glass.fabContentColor,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = if (isMr) "व्हिडिओ एडिटर प्रो (Video Editor Pro)" else "Video Editor Pro",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMr) {
                    "व्हिडिओ कट/ट्रिम करा, स्पीड (0.5x–2.0x) बदला, ऑडिओ म्यूट करा किंवा M4A ऑडिओ वेगळा काढा, रोटेट करा आणि HD फोटो फ्रेम कॅप्चर करा!"
                } else {
                    "Trim & cut clips precisely, speed up or slow-mo (0.5x–2.0x), mute or extract M4A audio, rotate 90°, and capture HD frames straight into Photo Editor."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onPickVideo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("video_pick_gallery_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "गॅलरीतून व्हिडिओ निवडा" else "Pick Video from Gallery",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
