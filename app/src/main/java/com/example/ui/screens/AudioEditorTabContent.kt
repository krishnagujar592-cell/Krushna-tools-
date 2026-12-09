package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.engine.VideoEditorEngine
import com.example.model.AppLanguage
import com.example.model.AudioEditParams
import com.example.model.AudioEqPreset
import com.example.model.AudioExportFormat
import com.example.model.AudioToolTab
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.MediaEditorUiState
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

private val AudioSpeedPresets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun AudioEditorTabContent(
    uiState: MediaEditorUiState,
    onPickAudio: () -> Unit,
    onPickSecondMergeAudio: () -> Unit,
    onClearSecondMergeAudio: () -> Unit,
    onLoadSampleAudio: () -> Unit,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onSelectAudioTab: (AudioToolTab) -> Unit,
    onUpdateAudioParams: ((AudioEditParams) -> AudioEditParams) -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onResetAudio: () -> Unit,
    onExportAudio: () -> Unit,
    onSaveLastExportToGallery: () -> Unit,
    onShareFile: (File, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMr = LocalAppLanguage.current == AppLanguage.MARATHI
    val glass = LocalGlassTokens.current
    val scroll = rememberScrollState()
    val audio = uiState.selectedAudio
    var micPermissionDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            onStartVoiceRecording()
        } else {
            micPermissionDenied = true
        }
    }

    fun requestOrStartRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionDenied = false
            onStartVoiceRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (micPermissionDenied) {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                accentTint = MaterialTheme.colorScheme.error
            ) {
                Text(
                    text = if (isMr) {
                        "व्हॉइस रेकॉर्ड करण्यासाठी मायक्रोफोन परवानगी आवश्यक आहे. तुम्ही त्याऐवजी गॅलरीतून ऑडिओ फाईल निवडू शकता."
                    } else {
                        "Microphone permission is required for voice recording. You can still pick any audio file from your phone."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Active Voice Recording Panel
        if (uiState.isRecordingVoice) {
            VoiceRecordingStudioCard(
                elapsedMs = uiState.recordingElapsedMs,
                level = uiState.recordingLevel,
                isMr = isMr,
                onStop = onStopVoiceRecording
            )
        } else if (audio == null) {
            AudioEditorEmptyHero(
                isMr = isMr,
                onPickAudio = onPickAudio,
                onRecordVoice = ::requestOrStartRecording,
                onLoadSample = onLoadSampleAudio
            )
        } else {
            // Live MediaPlayer state for the selected audio clip
            var isPlaying by remember(audio.uri) { mutableStateOf(false) }
            var currentPosMs by remember(audio.uri) { mutableLongStateOf(0L) }
            val mediaPlayer = remember(audio.uri) {
                runCatching {
                    MediaPlayer().apply {
                        setDataSource(context, audio.uri)
                        prepare()
                    }
                }.getOrNull()
            }

            DisposableEffect(audio.uri) {
                onDispose {
                    runCatching {
                        if (mediaPlayer?.isPlaying == true) mediaPlayer.stop()
                        mediaPlayer?.release()
                    }
                }
            }

            // Sync live speed & volume preview
            LaunchedEffect(mediaPlayer, uiState.audioParams.speedMultiplier, uiState.audioParams.volumeGain) {
                val mp = mediaPlayer ?: return@LaunchedEffect
                val vol = uiState.audioParams.volumeGain.coerceIn(0f, 1f)
                runCatching { mp.setVolume(vol, vol) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching {
                        val wasPlaying = mp.isPlaying
                        mp.playbackParams = mp.playbackParams.setSpeed(uiState.audioParams.speedMultiplier.coerceIn(0.5f, 2.0f))
                        if (!wasPlaying && mp.isPlaying) mp.pause()
                    }
                }
            }

            LaunchedEffect(audio.uri, isPlaying, uiState.audioParams.trimStartMs, uiState.audioParams.trimEndMs) {
                while (isPlaying) {
                    val mp = mediaPlayer
                    if (mp != null) {
                        val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                        currentPosMs = pos
                        if (pos >= uiState.audioParams.trimEndMs && uiState.audioParams.trimEndMs > uiState.audioParams.trimStartMs) {
                            runCatching { mp.seekTo(uiState.audioParams.trimStartMs.toInt()) }
                        }
                        if (!runCatching { mp.isPlaying }.getOrDefault(false)) {
                            isPlaying = false
                        }
                    }
                    delay(140L)
                }
            }

            // 1. Top Quick Bar (Change, Record, Reset)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedButton(
                        onClick = onPickAudio,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("audio_change_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "नवीन ऑडिओ" else "Change", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            runCatching { mediaPlayer?.pause() }
                            isPlaying = false
                            requestOrStartRecording()
                        },
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("audio_record_new_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "रेकॉर्ड करा" else "Record", style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onResetAudio,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("audio_reset_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "रीसेट" else "Reset", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 2. Live Waveform Player Card
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentTint = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(glass.primaryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = glass.fabContentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = audio.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val chLabel = if (audio.channelCount == 1) "Mono" else "Stereo"
                            Text(
                                text = "${audio.sampleRate / 1000} kHz • $chLabel • ${audio.bitrateKbps} kbps • ${VideoEditorEngine.formatDurationMs(audio.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val mp = mediaPlayer ?: return@IconButton
                                if (isPlaying) {
                                    runCatching { mp.pause() }
                                    isPlaying = false
                                } else {
                                    runCatching {
                                        if (mp.currentPosition < uiState.audioParams.trimStartMs || mp.currentPosition >= uiState.audioParams.trimEndMs) {
                                            mp.seekTo(uiState.audioParams.trimStartMs.toInt())
                                        }
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("audio_play_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Real Waveform Visualizer Bars
                    AudioWaveformCanvas(
                        bars = audio.waveformBars,
                        progressFraction = (currentPosMs.toFloat() / audio.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        trimStartFraction = (uiState.audioParams.trimStartMs.toFloat() / audio.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        trimEndFraction = (uiState.audioParams.trimEndMs.toFloat() / audio.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        activeColor = MaterialTheme.colorScheme.primary,
                        trimColor = MaterialTheme.colorScheme.secondary,
                        inactiveColor = MaterialTheme.colorScheme.outlineVariant
                    )

                    // Playhead scrubber
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = VideoEditorEngine.formatDurationMs(currentPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = currentPosMs.toFloat().coerceIn(0f, audio.durationMs.toFloat().coerceAtLeast(1f)),
                            onValueChange = { pos ->
                                currentPosMs = pos.toLong()
                                runCatching { mediaPlayer?.seekTo(pos.toInt()) }
                            },
                            valueRange = 0f..audio.durationMs.toFloat().coerceAtLeast(1f),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = VideoEditorEngine.formatDurationMs(audio.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Audio Tool Tabs Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioToolTab.entries) { tab ->
                    val selected = uiState.activeAudioTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAudioTab(tab) },
                        label = {
                            Text(
                                text = if (isMr) tab.labelMr else tab.labelEn,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(audioTabIcon(tab), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("audio_tab_${tab.name.lowercase()}"),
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

            // 4. Active Tool Controls Panel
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
                    val p = uiState.audioParams
                    when (uiState.activeAudioTab) {
                        AudioToolTab.TRIM_FADE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMr) "ऑडिओ कट / रिंगटोन कटर" else "Trim & Ringtone Cutter",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val clipLen = (p.trimEndMs - p.trimStartMs).coerceAtLeast(0L)
                                Text(
                                    text = "${VideoEditorEngine.formatDurationMs(p.trimStartMs)} – ${VideoEditorEngine.formatDurationMs(p.trimEndMs)} (${VideoEditorEngine.formatDurationMs(clipLen)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val totalF = audio.durationMs.toFloat().coerceAtLeast(1000f)
                            RangeSlider(
                                value = p.trimStartMs.toFloat().coerceIn(0f, totalF)..p.trimEndMs.toFloat().coerceIn(0f, totalF),
                                onValueChange = { range ->
                                    onUpdateTrimRange(range.start.toLong(), range.endInclusive.toLong())
                                    runCatching { mediaPlayer?.seekTo(range.start.toInt()) }
                                    currentPosMs = range.start.toLong()
                                },
                                valueRange = 0f..totalF,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            AudioLabeledSlider(
                                label = if (isMr) "फेड-इन (Fade In)" else "Fade-In Smooth Start",
                                valueText = "%.1fs".format(p.fadeInSec),
                                value = p.fadeInSec,
                                range = 0f..5f,
                                onValueChange = { v -> onUpdateAudioParams { it.copy(fadeInSec = v) } }
                            )
                            AudioLabeledSlider(
                                label = if (isMr) "फेड-आउट (Fade Out)" else "Fade-Out Smooth End",
                                valueText = "%.1fs".format(p.fadeOutSec),
                                value = p.fadeOutSec,
                                range = 0f..5f,
                                onValueChange = { v -> onUpdateAudioParams { it.copy(fadeOutSec = v) } }
                            )
                        }

                        AudioToolTab.VOLUME_EQ -> {
                            AudioLabeledSlider(
                                label = if (isMr) "व्हॉल्यूम बूस्टर (Volume Boost)" else "Volume Booster (0% – 250%)",
                                valueText = "${(p.volumeGain * 100).roundToInt()}%",
                                value = p.volumeGain,
                                range = 0f..2.5f,
                                onValueChange = { v -> onUpdateAudioParams { it.copy(volumeGain = v) } }
                            )

                            Text(
                                text = if (isMr) "स्टुडिओ इक्वेलायझर (EQ Presets)" else "Studio EQ & Tone Presets",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AudioEqPreset.entries) { preset ->
                                    FilterChip(
                                        selected = p.eqPreset == preset,
                                        onClick = { onUpdateAudioParams { it.copy(eqPreset = preset) } },
                                        label = { Text(if (isMr) preset.labelMr else preset.labelEn) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMr) "मोनो मिक्सडाऊन (Mono Audio)" else "Mono Channel Mixdown",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = p.monoMix,
                                    onCheckedChange = { checked -> onUpdateAudioParams { it.copy(monoMix = checked) } }
                                )
                            }
                        }

                        AudioToolTab.SPEED_FX -> {
                            Text(
                                text = if (isMr) "ऑडिओ स्पीड / पिच (Speed)" else "Audio Speed & Tempo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AudioSpeedPresets) { spd ->
                                    val selected = kotlin.math.abs(p.speedMultiplier - spd) < 0.03f
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateAudioParams { it.copy(speedMultiplier = spd) } },
                                        label = { Text("${spd}x", fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }

                            AudioLabeledSlider(
                                label = if (isMr) "इको / रिव्हर्ब इफेक्ट (Echo FX)" else "Studio Echo / Reverb FX",
                                valueText = "${(p.echoAmount * 100).roundToInt()}%",
                                value = p.echoAmount,
                                range = 0f..0.72f,
                                onValueChange = { v -> onUpdateAudioParams { it.copy(echoAmount = v) } }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMr) "रिव्हर्स ऑडिओ (Reverse Audio)" else "Reverse Audio Playback",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (isMr) "ऑडिओ उलट्या क्रमाने एक्सपोर्ट होईल" else "Reverses the entire track backwards on export",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = p.reverseAudio,
                                    onCheckedChange = { checked -> onUpdateAudioParams { it.copy(reverseAudio = checked) } }
                                )
                            }
                        }

                        AudioToolTab.MERGE_EXPORT -> {
                            Text(
                                text = if (isMr) "दोन ऑडिओ एकत्र करा (Audio Merger)" else "Merge / Join 2nd Audio Clip",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val second = uiState.mergeSecondAudio
                            if (second == null) {
                                OutlinedButton(
                                    onClick = onPickSecondMergeAudio,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("audio_pick_merge_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isMr) "जोडण्यासाठी २रा ऑडिओ निवडा" else "Select 2nd Audio Clip to Append")
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "+ ${second.displayName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = VideoEditorEngine.formatDurationMs(second.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = onClearSecondMergeAudio) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove 2nd audio")
                                    }
                                }
                            }

                            Text(
                                text = if (isMr) "आउटपुट फॉरमॅट (Convert Format)" else "Export Audio Format",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AudioExportFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = p.exportFormat == fmt,
                                        onClick = { onUpdateAudioParams { it.copy(exportFormat = fmt) } },
                                        label = { Text(fmt.label, fontWeight = FontWeight.SemiBold) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Primary Export Audio Button
            Button(
                onClick = onExportAudio,
                enabled = !uiState.isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("audio_export_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) {
                        "ऑडिओ सेव्ह करा (${uiState.audioParams.exportFormat.label})"
                    } else {
                        "Export & Save Audio (${uiState.audioParams.exportFormat.label})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // 6. Exported Audio Result Card
            val exported = uiState.lastExport
            if (exported != null && exported.mimeType.startsWith("audio/")) {
                ExportResultGlassCard(
                    file = exported.file,
                    mimeType = exported.mimeType,
                    savedToGallery = exported.savedToGallery,
                    isMr = isMr,
                    onSaveGallery = onSaveLastExportToGallery,
                    onShare = { onShareFile(exported.file, exported.mimeType) }
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AudioEditorEmptyHero(
    isMr: Boolean,
    onPickAudio: () -> Unit,
    onRecordVoice: () -> Unit,
    onLoadSample: () -> Unit
) {
    val glass = LocalGlassTokens.current
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentTint = Color(0xFF8B5CF6)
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
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = glass.fabContentColor,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = if (isMr) "ऑडिओ एडिटर प्रो (Audio Editor Pro)" else "Audio Editor Pro",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMr) {
                    "ऑडिओ कट/रिंगटोन मेकर, व्हॉइस रेकॉर्डर, व्हॉल्यूम बूस्टर (250%), बेस बूस्ट व EQ, स्पीड (0.5x–2x), इको FX, रिव्हर्स ऑडिओ, मर्ज आणि M4A/WAV कन्व्हर्टर!"
                } else {
                    "Cut & ringtone maker, studio voice recorder, 250% volume booster, 6 EQ presets, speed (0.5x–2x), echo FX, reverse audio, audio merger & M4A/WAV converter."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onPickAudio,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("audio_pick_file_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "फोनमधून ऑडिओ निवडा" else "Pick Audio File",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRecordVoice,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("audio_record_voice_btn"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isMr) "व्हॉइस रेकॉर्ड" else "Record Voice", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onLoadSample,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("audio_sample_btn"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isMr) "सॅम्पल ट्रॅक" else "Sample Track", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun VoiceRecordingStudioCard(
    elapsedMs: Long,
    level: Float,
    isMr: Boolean,
    onStop: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentTint = Color(0xFFEF4444)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size((66 + level * 20).dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Recording", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            Text(
                text = VideoEditorEngine.formatDurationMs(elapsedMs),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isMr) "स्टुडिओ व्हॉइस रेकॉर्डिंग सुरू आहे…" else "Recording HD studio voice…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("audio_stop_record_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMr) "थांबवा आणि एडिट करा" else "Stop & Edit Recording",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AudioWaveformCanvas(
    bars: List<Float>,
    progressFraction: Float,
    trimStartFraction: Float,
    trimEndFraction: Float,
    activeColor: Color,
    trimColor: Color,
    inactiveColor: Color
) {
    val safeBars = if (bars.isEmpty()) List(40) { 0.35f } else bars
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
    ) {
        val count = safeBars.size
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val centerY = size.height / 2f

        for (i in 0 until count) {
            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
            val amp = safeBars[i].coerceIn(0.12f, 1.0f)
            val barH = (size.height * amp).coerceAtLeast(8f)
            val x = i * (barWidth + gap)
            val color = when {
                frac < trimStartFraction || frac > trimEndFraction -> inactiveColor.copy(alpha = 0.35f)
                frac <= progressFraction -> activeColor
                else -> trimColor.copy(alpha = 0.72f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun AudioLabeledSlider(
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

private fun audioTabIcon(tab: AudioToolTab): ImageVector = when (tab) {
    AudioToolTab.TRIM_FADE -> Icons.Filled.ContentCut
    AudioToolTab.VOLUME_EQ -> Icons.Filled.Equalizer
    AudioToolTab.SPEED_FX -> Icons.Filled.Speed
    AudioToolTab.MERGE_EXPORT -> Icons.Filled.MergeType
}
