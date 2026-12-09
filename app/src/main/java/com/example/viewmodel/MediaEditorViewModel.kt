package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.AudioEditorEngine
import com.example.engine.PhotoEditorEngine
import com.example.engine.VideoEditorEngine
import com.example.model.AudioEditParams
import com.example.model.AudioMetadataInfo
import com.example.model.AudioToolTab
import com.example.model.MediaEditorMode
import com.example.model.MediaExportResult
import com.example.model.PhotoDrawStroke
import com.example.model.PhotoEditParams
import com.example.model.PhotoToolTab
import com.example.model.VideoExportSpeed
import com.example.model.VideoMetadataInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class MediaEditorUiState(
    val mode: MediaEditorMode = MediaEditorMode.PHOTO,
    val activePhotoTab: PhotoToolTab = PhotoToolTab.FILTERS,
    val sourcePhotoBitmap: Bitmap? = null,
    val previewPhotoBitmap: Bitmap? = null,
    val photoParams: PhotoEditParams = PhotoEditParams(),
    val photoUndoStack: List<PhotoEditParams> = emptyList(),
    val drawBrushColorArgb: Int = 0xFFD49A6A.toInt(),
    val drawBrushWidthFactor: Float = 0.012f,
    val selectedVideo: VideoMetadataInfo? = null,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val muteVideoAudio: Boolean = false,
    val extraRotationDegrees: Int = 0,
    val videoSpeed: VideoExportSpeed = VideoExportSpeed.NORMAL,
    val capturedFrameBitmap: Bitmap? = null,
    val capturedFrameTimeMs: Long = 0L,
    val activeAudioTab: AudioToolTab = AudioToolTab.TRIM_FADE,
    val selectedAudio: AudioMetadataInfo? = null,
    val audioParams: AudioEditParams = AudioEditParams(),
    val mergeSecondAudio: AudioMetadataInfo? = null,
    val isRecordingVoice: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val recordingLevel: Float = 0f,
    val isProcessing: Boolean = false,
    val processingLabel: String = "",
    val lastExport: MediaExportResult? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class MediaEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext

    private val _uiState = MutableStateFlow(MediaEditorUiState())
    val uiState: StateFlow<MediaEditorUiState> = _uiState.asStateFlow()

    private var previewRenderJob: Job? = null
    private var voiceRecorder: MediaRecorder? = null
    private var voiceRecordingFile: File? = null
    private var recordingTickerJob: Job? = null

    fun setMode(mode: MediaEditorMode) {
        _uiState.update { it.copy(mode = mode, statusMessage = null, isError = false) }
    }

    fun setPhotoTab(tab: PhotoToolTab) {
        _uiState.update { it.copy(activePhotoTab = tab) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    // -------------------------------------------------------------------------
    // PHOTO EDITOR ACTIONS
    // -------------------------------------------------------------------------

    fun loadPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Loading photo…", statusMessage = null, isError = false) }
            val decoded = withContext(Dispatchers.IO) {
                PhotoEditorEngine.decodeSampledBitmap(appContext, uri, maxDim = 2048)
            }
            if (decoded == null) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = "Could not open this image. Try another photo.",
                        isError = true
                    )
                }
                return@launch
            }
            val freshParams = PhotoEditParams()
            val preview = withContext(Dispatchers.IO) {
                PhotoEditorEngine.renderEditedPhoto(decoded, freshParams, maxOutputDim = 1080)
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.PHOTO,
                    sourcePhotoBitmap = decoded,
                    previewPhotoBitmap = preview,
                    photoParams = freshParams,
                    photoUndoStack = emptyList(),
                    lastExport = null,
                    isProcessing = false,
                    processingLabel = "",
                    statusMessage = "Photo ready (${decoded.width}×${decoded.height})",
                    isError = false
                )
            }
        }
    }

    fun loadSamplePhoto() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Preparing studio sample…", statusMessage = null, isError = false) }
            val sample = withContext(Dispatchers.IO) {
                PhotoEditorEngine.createStudioSamplePhoto()
            }
            val freshParams = PhotoEditParams()
            val preview = withContext(Dispatchers.IO) {
                PhotoEditorEngine.renderEditedPhoto(sample, freshParams, maxOutputDim = 1080)
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.PHOTO,
                    sourcePhotoBitmap = sample,
                    previewPhotoBitmap = preview,
                    photoParams = freshParams,
                    photoUndoStack = emptyList(),
                    lastExport = null,
                    isProcessing = false,
                    processingLabel = "",
                    statusMessage = "Studio sample photo loaded — try filters, crop, text & draw!",
                    isError = false
                )
            }
        }
    }

    fun updatePhotoParams(
        pushUndo: Boolean = true,
        debounceMs: Long = 0L,
        transform: (PhotoEditParams) -> PhotoEditParams
    ) {
        val current = _uiState.value
        val updated = transform(current.photoParams)
        if (updated == current.photoParams) return

        val nextUndo = if (pushUndo) {
            (current.photoUndoStack + current.photoParams).takeLast(25)
        } else {
            current.photoUndoStack
        }
        _uiState.update {
            it.copy(
                photoParams = updated,
                photoUndoStack = nextUndo,
                statusMessage = null,
                isError = false
            )
        }
        schedulePhotoPreviewRender(debounceMs)
    }

    fun rotatePhoto90(clockwise: Boolean = true) {
        updatePhotoParams(pushUndo = true) { p ->
            val delta = if (clockwise) 90 else 270
            p.copy(rotationDegrees = (p.rotationDegrees + delta) % 360)
        }
    }

    fun toggleFlipHorizontal() {
        updatePhotoParams(pushUndo = true) { p -> p.copy(flipHorizontal = !p.flipHorizontal) }
    }

    fun toggleFlipVertical() {
        updatePhotoParams(pushUndo = true) { p -> p.copy(flipVertical = !p.flipVertical) }
    }

    fun setDrawBrushColor(colorArgb: Int) {
        _uiState.update { it.copy(drawBrushColorArgb = colorArgb) }
    }

    fun setDrawBrushWidth(widthFactor: Float) {
        _uiState.update { it.copy(drawBrushWidthFactor = widthFactor.coerceIn(0.005f, 0.04f)) }
    }

    fun addDrawStroke(points: List<Pair<Float, Float>>) {
        if (points.size < 2) return
        val s = _uiState.value
        val stroke = PhotoDrawStroke(
            points = points,
            colorArgb = s.drawBrushColorArgb,
            widthFactor = s.drawBrushWidthFactor
        )
        updatePhotoParams(pushUndo = true) { p ->
            p.copy(strokes = p.strokes + stroke)
        }
    }

    fun undoLastStroke() {
        updatePhotoParams(pushUndo = true) { p ->
            if (p.strokes.isEmpty()) p else p.copy(strokes = p.strokes.dropLast(1))
        }
    }

    fun clearAllStrokes() {
        updatePhotoParams(pushUndo = true) { p ->
            if (p.strokes.isEmpty()) p else p.copy(strokes = emptyList())
        }
    }

    fun undoPhotoEdit() {
        val current = _uiState.value
        if (current.photoUndoStack.isEmpty()) return
        val previous = current.photoUndoStack.last()
        _uiState.update {
            it.copy(
                photoParams = previous,
                photoUndoStack = current.photoUndoStack.dropLast(1)
            )
        }
        schedulePhotoPreviewRender(0L)
    }

    fun resetPhotoEdits() {
        val current = _uiState.value
        if (current.photoParams == PhotoEditParams()) return
        _uiState.update {
            it.copy(
                photoUndoStack = (current.photoUndoStack + current.photoParams).takeLast(25),
                photoParams = PhotoEditParams(),
                statusMessage = "Photo edits reset to original",
                isError = false
            )
        }
        schedulePhotoPreviewRender(0L)
    }

    private fun schedulePhotoPreviewRender(debounceMs: Long) {
        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val snapshot = _uiState.value
            val source = snapshot.sourcePhotoBitmap ?: return@launch
            val params = snapshot.photoParams
            val rendered = withContext(Dispatchers.Default) {
                PhotoEditorEngine.renderEditedPhoto(source, params, maxOutputDim = 1080)
            }
            _uiState.update { it.copy(previewPhotoBitmap = rendered) }
        }
    }

    fun exportEditedPhoto(saveToGallery: Boolean = true) {
        val snapshot = _uiState.value
        val source = snapshot.sourcePhotoBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Rendering HD photo…", statusMessage = null, isError = false) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val hdBitmap = PhotoEditorEngine.renderEditedPhoto(source, snapshot.photoParams, maxOutputDim = 2048)
                    val file = PhotoEditorEngine.exportPhotoFile(appContext, hdBitmap, "KrushnaPhoto")
                    if (hdBitmap !== source) hdBitmap.recycle()
                    val saved = if (saveToGallery) PhotoEditorEngine.savePhotoToGallery(appContext, file) else false
                    MediaExportResult(
                        file = file,
                        mimeType = "image/jpeg",
                        label = file.name,
                        savedToGallery = saved
                    )
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        lastExport = result,
                        statusMessage = if (result.savedToGallery) {
                            "HD Photo saved to Gallery/Pictures/PDFKrushnaStudio!"
                        } else {
                            "HD Photo exported — tap Share or Save."
                        },
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = e.message ?: "Photo export failed.",
                        isError = true
                    )
                }
            }
        }
    }

    fun exportEditedPhotoAsPdf(onPdfReady: (File) -> Unit = {}) {
        val snapshot = _uiState.value
        val source = snapshot.sourcePhotoBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Creating HD PDF…", statusMessage = null, isError = false) }
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    val hdBitmap = PhotoEditorEngine.renderEditedPhoto(source, snapshot.photoParams, maxOutputDim = 1800)
                    val doc = PdfDocument()
                    val pageWidth = 1080
                    val pageHeight = ((hdBitmap.height.toFloat() / hdBitmap.width.coerceAtLeast(1)) * pageWidth)
                        .toInt()
                        .coerceIn(600, 1920)
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                    val page = doc.startPage(pageInfo)
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(hdBitmap, null, Rect(0, 0, pageWidth, pageHeight), paint)
                    doc.finishPage(page)
                    if (hdBitmap !== source) hdBitmap.recycle()

                    val outDir = File(appContext.filesDir, "media_editor_exports").apply { mkdirs() }
                    val outFile = File(outDir, "PhotoStudio_${System.currentTimeMillis()}.pdf")
                    FileOutputStream(outFile).use { doc.writeTo(it) }
                    doc.close()
                    outFile
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        lastExport = MediaExportResult(
                            file = pdfFile,
                            mimeType = "application/pdf",
                            label = pdfFile.name,
                            savedToGallery = false
                        ),
                        statusMessage = "Edited photo converted to PDF & added to Vault!",
                        isError = false
                    )
                }
                onPdfReady(pdfFile)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = e.message ?: "PDF creation failed.",
                        isError = true
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // VIDEO EDITOR ACTIONS
    // -------------------------------------------------------------------------

    fun loadVideoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Analyzing video…", statusMessage = null, isError = false) }
            val info = withContext(Dispatchers.IO) {
                VideoEditorEngine.inspectVideo(appContext, uri)
            }
            if (info == null) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = "Could not inspect this video. Please choose an MP4/MOV clip.",
                        isError = true
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.VIDEO,
                    selectedVideo = info,
                    trimStartMs = 0L,
                    trimEndMs = info.durationMs,
                    muteVideoAudio = false,
                    extraRotationDegrees = 0,
                    videoSpeed = VideoExportSpeed.NORMAL,
                    capturedFrameBitmap = null,
                    capturedFrameTimeMs = 0L,
                    lastExport = null,
                    isProcessing = false,
                    processingLabel = "",
                    statusMessage = "Loaded ${info.displayName} (${VideoEditorEngine.formatDurationMs(info.durationMs)})",
                    isError = false
                )
            }
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val duration = _uiState.value.selectedVideo?.durationMs ?: return
        val clampedStart = startMs.coerceIn(0L, (duration - 500L).coerceAtLeast(0L))
        val clampedEnd = endMs.coerceIn((clampedStart + 500L).coerceAtMost(duration), duration)
        _uiState.update { it.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd) }
    }

    fun setMuteVideoAudio(mute: Boolean) {
        _uiState.update { it.copy(muteVideoAudio = mute) }
    }

    fun rotateVideo90() {
        _uiState.update { it.copy(extraRotationDegrees = (it.extraRotationDegrees + 90) % 360) }
    }

    fun setVideoSpeed(speed: VideoExportSpeed) {
        _uiState.update { it.copy(videoSpeed = speed) }
    }

    fun exportEditedVideo(saveToGallery: Boolean = true) {
        val s = _uiState.value
        val video = s.selectedVideo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Exporting MP4 (${s.videoSpeed.label})…",
                    statusMessage = null,
                    isError = false
                )
            }
            try {
                val result = withContext(Dispatchers.IO) {
                    val outFile = VideoEditorEngine.processVideoToMp4(
                        context = appContext,
                        sourceUri = video.uri,
                        startMs = s.trimStartMs,
                        endMs = s.trimEndMs,
                        muteAudio = s.muteVideoAudio,
                        extraRotationDegrees = s.extraRotationDegrees,
                        baseRotationDegrees = video.rotation,
                        speedMultiplier = s.videoSpeed.multiplier
                    )
                    val saved = if (saveToGallery) {
                        VideoEditorEngine.saveVideoOrAudioToGallery(appContext, outFile, "video/mp4")
                    } else false
                    MediaExportResult(
                        file = outFile,
                        mimeType = "video/mp4",
                        label = outFile.name,
                        savedToGallery = saved
                    )
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        lastExport = result,
                        statusMessage = if (result.savedToGallery) {
                            "Edited MP4 saved to Gallery/Movies/PDFKrushnaStudio!"
                        } else {
                            "Edited MP4 ready to Share!"
                        },
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = e.message ?: "Video export failed.",
                        isError = true
                    )
                }
            }
        }
    }

    fun extractAudioTrack(saveToGallery: Boolean = true) {
        val s = _uiState.value
        val video = s.selectedVideo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Extracting M4A audio…",
                    statusMessage = null,
                    isError = false
                )
            }
            try {
                val result = withContext(Dispatchers.IO) {
                    val outFile = VideoEditorEngine.extractAudioToM4a(
                        context = appContext,
                        sourceUri = video.uri,
                        startMs = s.trimStartMs,
                        endMs = s.trimEndMs
                    )
                    val saved = if (saveToGallery) {
                        VideoEditorEngine.saveVideoOrAudioToGallery(appContext, outFile, "audio/mp4")
                    } else false
                    MediaExportResult(
                        file = outFile,
                        mimeType = "audio/mp4",
                        label = outFile.name,
                        savedToGallery = saved
                    )
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        lastExport = result,
                        statusMessage = if (result.savedToGallery) {
                            "Audio (.m4a) saved to Music/PDFKrushnaStudio!"
                        } else {
                            "Audio extracted — tap Share to send."
                        },
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = e.message ?: "Audio extraction failed.",
                        isError = true
                    )
                }
            }
        }
    }

    fun captureVideoFrame(timeMs: Long) {
        val video = _uiState.value.selectedVideo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Capturing HD frame…", statusMessage = null, isError = false) }
            val frame = withContext(Dispatchers.IO) {
                VideoEditorEngine.captureFrameAt(appContext, video.uri, timeMs)
            }
            if (frame == null) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = "Could not capture frame at ${VideoEditorEngine.formatDurationMs(timeMs)}.",
                        isError = true
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    processingLabel = "",
                    capturedFrameBitmap = frame,
                    capturedFrameTimeMs = timeMs,
                    statusMessage = "Captured HD frame at ${VideoEditorEngine.formatDurationMs(timeMs)}!",
                    isError = false
                )
            }
        }
    }

    fun saveCapturedFrameToGallery() {
        val frame = _uiState.value.capturedFrameBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Saving frame…") }
            val result = withContext(Dispatchers.IO) {
                val file = PhotoEditorEngine.exportPhotoFile(appContext, frame, "VideoFrame")
                val saved = PhotoEditorEngine.savePhotoToGallery(appContext, file)
                MediaExportResult(file = file, mimeType = "image/jpeg", label = file.name, savedToGallery = saved)
            }
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    processingLabel = "",
                    lastExport = result,
                    statusMessage = if (result.savedToGallery) "HD Frame saved to Gallery!" else "Frame exported.",
                    isError = false
                )
            }
        }
    }

    fun editCapturedFrameInPhotoEditor() {
        val frame = _uiState.value.capturedFrameBitmap ?: return
        viewModelScope.launch {
            val freshParams = PhotoEditParams()
            val preview = withContext(Dispatchers.Default) {
                PhotoEditorEngine.renderEditedPhoto(frame, freshParams, maxOutputDim = 1080)
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.PHOTO,
                    sourcePhotoBitmap = frame,
                    previewPhotoBitmap = preview,
                    photoParams = freshParams,
                    photoUndoStack = emptyList(),
                    statusMessage = "Video frame opened in Photo Editor Pro!",
                    isError = false
                )
            }
        }
    }

    fun saveLastExportToGallery() {
        val export = _uiState.value.lastExport ?: return
        if (export.savedToGallery) return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                when {
                    export.mimeType.startsWith("image/") -> PhotoEditorEngine.savePhotoToGallery(appContext, export.file)
                    export.mimeType.startsWith("video/") || export.mimeType.startsWith("audio/") ->
                        VideoEditorEngine.saveVideoOrAudioToGallery(appContext, export.file, export.mimeType)
                    else -> false
                }
            }
            _uiState.update {
                it.copy(
                    lastExport = export.copy(savedToGallery = saved),
                    statusMessage = if (saved) "Saved to Phone Gallery!" else "Use Share button to save this file.",
                    isError = !saved
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // AUDIO EDITOR & VOICE RECORDER ACTIONS
    // -------------------------------------------------------------------------

    fun setAudioTab(tab: AudioToolTab) {
        _uiState.update { it.copy(activeAudioTab = tab) }
    }

    fun loadAudioFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Analyzing audio waveform…", statusMessage = null, isError = false) }
            val info = withContext(Dispatchers.IO) {
                AudioEditorEngine.inspectAudio(appContext, uri)
            }
            if (info == null) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = "Could not open this audio file. Try MP3, M4A, or WAV.",
                        isError = true
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.AUDIO,
                    selectedAudio = info,
                    audioParams = AudioEditParams(trimStartMs = 0L, trimEndMs = info.durationMs),
                    mergeSecondAudio = null,
                    lastExport = null,
                    isProcessing = false,
                    processingLabel = "",
                    statusMessage = "Loaded ${info.displayName} (${VideoEditorEngine.formatDurationMs(info.durationMs)})",
                    isError = false
                )
            }
        }
    }

    fun loadSampleAudio() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Creating studio track…", statusMessage = null, isError = false) }
            val sampleFile = withContext(Dispatchers.IO) {
                AudioEditorEngine.createStudioSampleAudio(appContext)
            }
            val uri = Uri.fromFile(sampleFile)
            val info = withContext(Dispatchers.IO) {
                AudioEditorEngine.inspectAudio(appContext, uri)
            }
            if (info == null) {
                _uiState.update { it.copy(isProcessing = false, processingLabel = "", statusMessage = "Failed to load sample track.", isError = true) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    mode = MediaEditorMode.AUDIO,
                    selectedAudio = info,
                    audioParams = AudioEditParams(trimStartMs = 0L, trimEndMs = info.durationMs),
                    mergeSecondAudio = null,
                    lastExport = null,
                    isProcessing = false,
                    processingLabel = "",
                    statusMessage = "Studio sample track ready — try Cut, Volume Boost, EQ, Speed & Echo!",
                    isError = false
                )
            }
        }
    }

    fun startVoiceRecording() {
        if (_uiState.value.isRecordingVoice) return
        try {
            val outDir = File(appContext.filesDir, "media_editor_exports").apply { mkdirs() }
            val outFile = File(outDir, "VoiceStudio_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            voiceRecorder = recorder
            voiceRecordingFile = outFile
            val startTime = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRecordingVoice = true,
                    recordingElapsedMs = 0L,
                    recordingLevel = 0.2f,
                    statusMessage = "Recording studio voice…",
                    isError = false
                )
            }
            recordingTickerJob?.cancel()
            recordingTickerJob = viewModelScope.launch {
                while (_uiState.value.isRecordingVoice) {
                    val amp = runCatching { voiceRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val norm = (amp / 22000f).coerceIn(0.08f, 1.0f)
                    _uiState.update {
                        it.copy(
                            recordingElapsedMs = System.currentTimeMillis() - startTime,
                            recordingLevel = norm
                        )
                    }
                    delay(120L)
                }
            }
        } catch (e: Exception) {
            releaseVoiceRecorder()
            _uiState.update {
                it.copy(
                    isRecordingVoice = false,
                    statusMessage = e.message ?: "Microphone unavailable on this device.",
                    isError = true
                )
            }
        }
    }

    fun stopVoiceRecording() {
        if (!_uiState.value.isRecordingVoice) return
        recordingTickerJob?.cancel()
        val recorded = voiceRecordingFile
        runCatching { voiceRecorder?.stop() }
        releaseVoiceRecorder()
        _uiState.update { it.copy(isRecordingVoice = false, recordingLevel = 0f) }

        if (recorded != null && recorded.exists() && recorded.length() > 512L) {
            loadAudioFromUri(Uri.fromFile(recorded))
        } else {
            _uiState.update {
                it.copy(
                    statusMessage = "Recording was too short. Hold for at least 1 second.",
                    isError = true
                )
            }
        }
    }

    private fun releaseVoiceRecorder() {
        runCatching { voiceRecorder?.reset() }
        runCatching { voiceRecorder?.release() }
        voiceRecorder = null
    }

    fun updateAudioParams(transform: (AudioEditParams) -> AudioEditParams) {
        _uiState.update { it.copy(audioParams = transform(it.audioParams), statusMessage = null, isError = false) }
    }

    fun updateAudioTrimRange(startMs: Long, endMs: Long) {
        val duration = _uiState.value.selectedAudio?.durationMs ?: return
        val clampedStart = startMs.coerceIn(0L, (duration - 400L).coerceAtLeast(0L))
        val clampedEnd = endMs.coerceIn((clampedStart + 400L).coerceAtMost(duration), duration)
        _uiState.update {
            it.copy(audioParams = it.audioParams.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd))
        }
    }

    fun resetAudioParams() {
        val duration = _uiState.value.selectedAudio?.durationMs ?: 0L
        _uiState.update {
            it.copy(
                audioParams = AudioEditParams(trimStartMs = 0L, trimEndMs = duration),
                mergeSecondAudio = null,
                statusMessage = "Audio settings reset to original",
                isError = false
            )
        }
    }

    fun loadMergeSecondAudio(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, processingLabel = "Loading 2nd audio track…") }
            val info = withContext(Dispatchers.IO) {
                AudioEditorEngine.inspectAudio(appContext, uri)
            }
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    processingLabel = "",
                    mergeSecondAudio = info,
                    statusMessage = if (info != null) "Ready to merge with ${info.displayName}" else "Could not open 2nd audio clip.",
                    isError = info == null
                )
            }
        }
    }

    fun clearMergeSecondAudio() {
        _uiState.update { it.copy(mergeSecondAudio = null) }
    }

    fun openLastAudioInEditor() {
        val export = _uiState.value.lastExport ?: return
        if (export.mimeType.startsWith("audio/")) {
            loadAudioFromUri(Uri.fromFile(export.file))
        }
    }

    fun exportEditedAudio(saveToGallery: Boolean = true) {
        val s = _uiState.value
        val audio = s.selectedAudio ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Rendering ${s.audioParams.exportFormat.label}…",
                    statusMessage = null,
                    isError = false
                )
            }
            try {
                val result = withContext(Dispatchers.IO) {
                    val outFile = AudioEditorEngine.processAudio(
                        context = appContext,
                        sourceUri = audio.uri,
                        params = s.audioParams,
                        mergeSecondUri = s.mergeSecondAudio?.uri
                    )
                    val actualMime = if (outFile.extension.equals("wav", ignoreCase = true)) "audio/wav" else "audio/mp4"
                    val saved = if (saveToGallery) {
                        VideoEditorEngine.saveVideoOrAudioToGallery(appContext, outFile, actualMime)
                    } else false
                    MediaExportResult(
                        file = outFile,
                        mimeType = actualMime,
                        label = outFile.name,
                        savedToGallery = saved
                    )
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        lastExport = result,
                        statusMessage = if (result.savedToGallery) {
                            "Edited audio saved to Music/PDFKrushnaStudio!"
                        } else {
                            "Audio exported — tap Share to send!"
                        },
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingLabel = "",
                        statusMessage = e.message ?: "Audio export failed.",
                        isError = true
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        releaseVoiceRecorder()
    }
}
