package com.example.model

import java.util.UUID

enum class EditorToolMode {
    SELECT,
    TEXT,
    REPLACE_COVER,
    HIGHLIGHT,
    DRAW,
    STAMP
}

enum class EditorFontFamily(val labelEn: String, val labelMr: String) {
    SANS("Sans", "सॅन्स"),
    SERIF("Serif", "सेरिफ"),
    MONO("Mono", "मोनो")
}

enum class EditorStampPreset(val label: String, val colorHex: Long) {
    APPROVED("APPROVED", 0xFF059669L),
    PAID("PAID", 0xFF0E6B74L),
    CONFIDENTIAL("CONFIDENTIAL", 0xFFC9312BL),
    VERIFIED("VERIFIED ✓", 0xFF2563EBL),
    URGENT("URGENT", 0xFFD97706L)
}

/**
 * Coordinates are normalized in [0f..1f] relative to the PDF page width/height so
 * preview positioning on any phone/tablet screen matches final exported PDF output accurately.
 */
data class PdfTextAnnotation(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float = 0.42f,
    val text: String,
    val fontSizeSp: Float = 16f,
    val colorHex: Long = 0xFF14171FL,
    val backgroundColorHex: Long? = null, // Non-null acts as clean whiteout / cover-and-replace patch
    val bold: Boolean = false,
    val italic: Boolean = false,
    val fontFamily: EditorFontFamily = EditorFontFamily.SANS
)

data class PdfHighlightAnnotation(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float = 0.46f,
    val heightNorm: Float = 0.036f,
    val colorHex: Long = 0xFFFFEB3BL
)

data class PdfStampAnnotation(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val text: String,
    val subText: String = "",
    val colorHex: Long = 0xFF059669L,
    val scale: Float = 1f
)

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class PdfInkStroke(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val points: List<NormalizedPoint>,
    val colorHex: Long = 0xFF111827L,
    val strokeWidthPt: Float = 3.2f
)

data class PdfEditorPageEdits(
    val texts: List<PdfTextAnnotation> = emptyList(),
    val highlights: List<PdfHighlightAnnotation> = emptyList(),
    val stamps: List<PdfStampAnnotation> = emptyList(),
    val strokes: List<PdfInkStroke> = emptyList()
)

data class PdfEditorSnapshot(
    val texts: List<PdfTextAnnotation> = emptyList(),
    val highlights: List<PdfHighlightAnnotation> = emptyList(),
    val stamps: List<PdfStampAnnotation> = emptyList(),
    val strokes: List<PdfInkStroke> = emptyList(),
    val extraBlankPages: Int = 0
) {
    val totalEditsCount: Int
        get() = texts.size + highlights.size + stamps.size + strokes.size + extraBlankPages
}
