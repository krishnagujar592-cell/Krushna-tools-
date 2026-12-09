package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.VideoMetadataInfo
import java.io.File
import java.nio.ByteBuffer

/**
 * Real native Android Video Processing Engine built on MediaExtractor, MediaMuxer,
 * and MediaMetadataRetriever (zero bloated native libraries, Play-policy compliant).
 *
 * Supports:
 * - Precise Trim / Cut (startMs..endMs)
 * - Mute / Remove Audio Track
 * - Speed Re-Timing (0.5x Slow-Mo .. 2.0x Fast-Forward)
 * - Lossless Rotation Metadata (0°/90°/180°/270°)
 * - Extract Audio Track (.m4a)
 * - Capture HD Video Frame to Photo
 * - Save directly to Phone Gallery (MediaStore.Video / MediaStore.Audio)
 */
object VideoEditorEngine {

    fun inspectVideo(context: Context, uri: Uri): VideoMetadataInfo? {
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null

                var name = "video_${System.currentTimeMillis()}.mp4"
                var size = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                    }
                }

                VideoMetadataInfo(
                    uri = uri,
                    displayName = name,
                    durationMs = durationMs.coerceAtLeast(1000L),
                    width = width,
                    height = height,
                    rotation = rotation,
                    sizeBytes = size,
                    hasAudio = hasAudio
                )
            } finally {
                retriever.release()
            }
        }.getOrNull()
    }

    /**
     * Captures a high-definition Bitmap frame from any timestamp in the video.
     */
    fun captureFrameAt(context: Context, uri: Uri, timeMs: Long): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(timeMs * 1000L)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Processes a video with Trim (startMs..endMs), optional Audio Mute, Rotation Hint,
     * and Playback Speed Re-Timing into a real playable MP4 file using MediaExtractor + MediaMuxer.
     */
    fun processVideoToMp4(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        muteAudio: Boolean,
        extraRotationDegrees: Int,
        baseRotationDegrees: Int,
        speedMultiplier: Float
    ): File {
        val outDir = File(context.filesDir, "media_editor_exports").apply { mkdirs() }
        val outFile = File(outDir, "VideoEdit_${System.currentTimeMillis()}.mp4")

        val extractor = MediaExtractor()
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false

        // When changing video speed (not 1.0x), drop audio track to prevent pitch/desync corruption
        val includeAudio = !muteAudio && kotlin.math.abs(speedMultiplier - 1.0f) < 0.05f

        try {
            extractor.setDataSource(context, sourceUri, null)
            val trackCount = extractor.trackCount
            val indexMap = HashMap<Int, Int>(trackCount)
            var bufferSize = 1024 * 1024

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                val isVideo = mime.startsWith("video/")
                val isAudio = mime.startsWith("audio/")

                if (isVideo || (isAudio && includeAudio)) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    indexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val maxInput = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (maxInput > bufferSize) bufferSize = maxInput
                    }
                }
            }

            if (indexMap.isEmpty()) {
                throw IllegalStateException("No supported video track found in this file.")
            }

            val finalRotation = ((baseRotationDegrees + extraRotationDegrees) % 360 + 360) % 360
            muxer.setOrientationHint(finalRotation)
            muxer.start()
            muxerStarted = true

            val startUs = (startMs.coerceAtLeast(0L)) * 1000L
            val endUs = (endMs.coerceAtLeast(startMs + 500L)) * 1000L
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val dstBuf = ByteBuffer.allocate(bufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            val firstTrackPtsUs = HashMap<Int, Long>()
            val lastWrittenPtsUs = HashMap<Int, Long>()

            while (true) {
                bufferInfo.offset = 0
                val sampleSize = extractor.readSampleData(dstBuf, 0)
                if (sampleSize < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0L) break
                if (sampleTimeUs > endUs) break

                val trackIndex = extractor.sampleTrackIndex
                val dstTrack = indexMap[trackIndex]
                if (dstTrack != null && sampleTimeUs >= startUs) {
                    val basePts = firstTrackPtsUs.getOrPut(trackIndex) { sampleTimeUs }
                    val relativePts = (sampleTimeUs - basePts).coerceAtLeast(0L)
                    var scaledPts = (relativePts / speedMultiplier.coerceIn(0.25f, 4f)).toLong()
                    val prevPts = lastWrittenPtsUs[trackIndex]
                    if (prevPts != null && scaledPts <= prevPts) {
                        scaledPts = prevPts + 1000L
                    }
                    lastWrittenPtsUs[trackIndex] = scaledPts

                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = scaledPts
                    @Suppress("DEPRECATION")
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, dstBuf, bufferInfo)
                }
                extractor.advance()
            }
        } finally {
            runCatching { if (muxerStarted) muxer.stop() }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }

        if (!outFile.exists() || outFile.length() == 0L) {
            throw IllegalStateException("Video export produced an empty file. Try adjusting the trim range.")
        }
        return outFile
    }

    /**
     * Extracts ONLY the audio track from the selected video into a standalone `.m4a` audio file.
     */
    fun extractAudioToM4a(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long
    ): File {
        val outDir = File(context.filesDir, "media_editor_exports").apply { mkdirs() }
        val outFile = File(outDir, "ExtractedAudio_${System.currentTimeMillis()}.m4a")

        val extractor = MediaExtractor()
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false

        try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var dstTrackIndex = -1
            var bufferSize = 512 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    audioTrackIndex = i
                    dstTrackIndex = muxer.addTrack(format)
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val maxInput = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (maxInput > bufferSize) bufferSize = maxInput
                    }
                    break
                }
            }

            if (audioTrackIndex < 0) {
                throw IllegalStateException("This video does not contain an audio track.")
            }

            muxer.start()
            muxerStarted = true

            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs.coerceAtLeast(startMs + 500L) * 1000L
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val dstBuf = ByteBuffer.allocate(bufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var firstPtsUs: Long? = null
            var lastPtsUs = -1L

            while (true) {
                val sampleSize = extractor.readSampleData(dstBuf, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0L || sampleTimeUs > endUs) break

                if (extractor.sampleTrackIndex == audioTrackIndex && sampleTimeUs >= startUs) {
                    val base = firstPtsUs ?: sampleTimeUs.also { firstPtsUs = it }
                    var rel = (sampleTimeUs - base).coerceAtLeast(0L)
                    if (rel <= lastPtsUs) rel = lastPtsUs + 500L
                    lastPtsUs = rel

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = rel
                    @Suppress("DEPRECATION")
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrackIndex, dstBuf, bufferInfo)
                }
                extractor.advance()
            }
        } finally {
            runCatching { if (muxerStarted) muxer.stop() }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }

        if (!outFile.exists() || outFile.length() == 0L) {
            throw IllegalStateException("Could not extract audio from this clip.")
        }
        return outFile
    }

    fun saveVideoOrAudioToGallery(context: Context, file: File, mimeType: String): Boolean {
        return runCatching {
            val isAudio = mimeType.startsWith("audio/")
            val collection = if (isAudio) {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val dir = if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/PDFKrushnaStudio")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "%02d:%02d".format(mins, secs)
    }
}
