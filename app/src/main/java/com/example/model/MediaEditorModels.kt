package com.example.model

import android.net.Uri
import java.io.File

enum class MediaEditorMode {
    PHOTO,
    VIDEO,
    AUDIO
}

enum class PhotoToolTab(val labelEn: String, val labelMr: String) {
    FILTERS("Filters", "फिल्टर्स"),
    ADJUST("Adjust", "अ‍ॅडजस्ट"),
    CROP_ROTATE("Crop & Turn", "क्रॉप व रोटेट"),
    TEXT("Text", "मजकूर"),
    DRAW("Draw", "ड्रॉ"),
    FRAME("Frames", "फ्रेम")
}

enum class PhotoFilterPreset(val labelEn: String, val labelMr: String) {
    ORIGINAL("Original", "मूळ"),
    IPHONE_VIVID("iOS Vivid", "आयफोन व्हिव्हिड"),
    MOCHA_LUXE("Mocha Luxe", "मोका चॉकलेट"),
    NOIR_BW("Noir B&W", "ब्लॅक & व्हाईट"),
    WARM_SUNSET("Sunset", "सनसेट"),
    COOL_NORDIC("Nordic", "कूल ब्लू"),
    CINEMA_TEAL("Cinema", "सिनेमा"),
    VINTAGE_SEPIA("Vintage", "व्हिंटेज"),
    HDR_POP("HDR Pop", "HDR पॉप"),
    MATTE_FADE("Matte", "मॅट फेड")
}

enum class PhotoCropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    STORY_9_16("9:16", 9f / 16f),
    WIDE_16_9("16:9", 16f / 9f),
    CLASSIC_3_2("3:2", 3f / 2f)
}

enum class PhotoFrameStyle(val labelEn: String, val labelMr: String) {
    NONE("None", "नाही"),
    POLAROID_WHITE("Polaroid", "पोलरॉइड"),
    CINEMA_DARK("Cinema", "सिनेमा"),
    CHOCOLATE_GOLD("Mocha Gold", "मोका गोल्ड"),
    ROUNDED_IOS("iOS Round", "आयफोन राऊंड")
}

enum class TextVerticalPosition(val labelEn: String, val labelMr: String, val yFraction: Float) {
    TOP("Top", "वर", 0.16f),
    CENTER("Center", "मध्य", 0.52f),
    BOTTOM("Bottom", "खाली", 0.86f)
}

data class PhotoDrawStroke(
    val points: List<Pair<Float, Float>>, // Normalized 0f..1f coordinates
    val colorArgb: Int,
    val widthFactor: Float = 0.012f
)

data class PhotoEditParams(
    val filter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val brightness: Float = 0f,      // -80f..+80f
    val contrast: Float = 1f,        // 0.5f..1.8f
    val saturation: Float = 1f,      // 0f..2.0f
    val warmth: Float = 0f,          // -40f..+40f
    val vignette: Float = 0f,        // 0f..1f
    val rotationDegrees: Int = 0,    // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: PhotoCropAspect = PhotoCropAspect.ORIGINAL,
    val frameStyle: PhotoFrameStyle = PhotoFrameStyle.NONE,
    val overlayText: String = "",
    val overlayTextColorArgb: Int = 0xFFFFFFFF.toInt(),
    val overlayTextSizeSp: Float = 36f,
    val overlayTextBgPill: Boolean = true,
    val overlayTextPosition: TextVerticalPosition = TextVerticalPosition.BOTTOM,
    val strokes: List<PhotoDrawStroke> = emptyList()
)

data class VideoMetadataInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val rotation: Int,
    val sizeBytes: Long,
    val hasAudio: Boolean
)

enum class VideoExportSpeed(val label: String, val multiplier: Float) {
    SLOW_HALF("0.5x", 0.5f),
    SLOW_075("0.75x", 0.75f),
    NORMAL("1.0x", 1.0f),
    FAST_15("1.5x", 1.5f),
    FAST_20("2.0x", 2.0f)
}

data class MediaExportResult(
    val file: File,
    val mimeType: String,
    val label: String,
    val savedToGallery: Boolean = false
)

enum class AudioToolTab(val labelEn: String, val labelMr: String) {
    TRIM_FADE("Trim & Fade", "कट व फेड"),
    VOLUME_EQ("Volume & EQ", "व्हॉल्यूम व EQ"),
    SPEED_FX("Speed & FX", "स्पीड व इफेक्ट्स"),
    MERGE_EXPORT("Merge & Convert", "मर्ज व कन्व्हर्ट")
}

enum class AudioEqPreset(val labelEn: String, val labelMr: String) {
    FLAT("Original", "मूळ"),
    BASS_BOOST("Bass Boost", "बेस बूस्ट"),
    VOCAL_CLARITY("Vocal Clear", "व्होकल क्लिअर"),
    WARM_LOFI("Warm Lo-Fi", "वॉर्म लो-फाय"),
    CRISP_TREBLE("Crisp HD", "क्रिस्प HD"),
    RADIO_VINTAGE("Vintage Radio", "व्हिंटेज रेडिओ")
}

enum class AudioExportFormat(val label: String, val extension: String, val mimeType: String) {
    M4A_AAC("M4A (AAC)", "m4a", "audio/mp4"),
    WAV_LOSSLESS("WAV (HD)", "wav", "audio/wav")
}

data class AudioMetadataInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val sampleRate: Int,
    val channelCount: Int,
    val bitrateKbps: Int,
    val sizeBytes: Long,
    val waveformBars: List<Float> = emptyList()
)

data class AudioEditParams(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val volumeGain: Float = 1.0f,        // 0.0f .. 2.5f (0% .. 250%)
    val speedMultiplier: Float = 1.0f,   // 0.5f .. 2.0f
    val fadeInSec: Float = 0f,           // 0f .. 5f
    val fadeOutSec: Float = 0f,          // 0f .. 5f
    val eqPreset: AudioEqPreset = AudioEqPreset.FLAT,
    val echoAmount: Float = 0f,          // 0f .. 0.75f
    val reverseAudio: Boolean = false,
    val monoMix: Boolean = false,
    val exportFormat: AudioExportFormat = AudioExportFormat.M4A_AAC
)

