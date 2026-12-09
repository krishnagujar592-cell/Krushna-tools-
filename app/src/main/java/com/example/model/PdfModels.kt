package com.example.model

import java.io.File

enum class ToolCategory(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val accentHex: Long,
    val iconKey: String
) {
    ORGANIZE(
        id = "organize",
        title = "Organize & Pages",
        shortTitle = "Organize",
        description = "Merge, split, reorder, extract, duplicate & interleave",
        accentHex = 0xFFC9312B,
        iconKey = "layers"
    ),
    GEOMETRY(
        id = "geometry",
        title = "Rotate & Geometry",
        shortTitle = "Geometry",
        description = "Rotate, flip, crop margins, scale, N-up & poster tile",
        accentHex = 0xFF0E6B74,
        iconKey = "crop_rotate"
    ),
    CONVERT_TO_PDF(
        id = "to_pdf",
        title = "Convert to PDF",
        shortTitle = "To PDF",
        description = "Turn photos, notes, code, tables & invoices into PDFs",
        accentHex = 0xFFD97706,
        iconKey = "note_add"
    ),
    CONVERT_FROM_PDF(
        id = "from_pdf",
        title = "Convert from PDF",
        shortTitle = "From PDF",
        description = "Export PNG, JPG, WebP, long scrolls, HTML & reports",
        accentHex = 0xFF2563EB,
        iconKey = "ios_share"
    ),
    COMPRESS(
        id = "compress",
        title = "Compress & Optimize",
        shortTitle = "Compress",
        description = "Shrink size, enhance scans, clean white & ink-saver",
        accentHex = 0xFF059669,
        iconKey = "compress"
    ),
    EDIT_STAMP(
        id = "stamp",
        title = "Edit, Stamp & Annotate",
        shortTitle = "Stamp",
        description = "Watermarks, official stamps, page numbers, borders & redact",
        accentHex = 0xFF9333EA,
        iconKey = "verified"
    ),
    COLOR_FILTERS(
        id = "filters",
        title = "Color & Visual Filters",
        shortTitle = "Filters",
        description = "Dark mode invert, sepia, blueprint, ink tones & themes",
        accentHex = 0xFFDB2777,
        iconKey = "palette"
    ),
    PAGE_SIZES(
        id = "sizes",
        title = "Page Sizes & Print",
        shortTitle = "Print Sizes",
        description = "A3–A6, US Letter, slides, ID cards, bindings & crop marks",
        accentHex = 0xFF4F46E5,
        iconKey = "aspect_ratio"
    ),
    TEMPLATES(
        id = "templates",
        title = "Templates & Forms",
        shortTitle = "Templates",
        description = "Planners, budgets, grids, checklists & business forms",
        accentHex = 0xFF0D9488,
        iconKey = "dashboard_customize"
    ),
    UTILITIES(
        id = "utilities",
        title = "Inspect & Utilities",
        shortTitle = "Utilities",
        description = "Inspector, compare PDFs, SHA-256, QR stamps & signatures",
        accentHex = 0xFFB45309,
        iconKey = "shield"
    )
}

enum class ToolInputKind {
    SINGLE_PDF,
    MULTI_PDF,
    DUAL_PDF,
    IMAGES,
    TEXT_EDITOR,
    TEMPLATE_FORM,
    QR_DATA
}

sealed interface ToolActionSpec {
    data class OrganizeOp(val mode: String) : ToolActionSpec
    data class GeometryOp(val mode: String, val value: Float = 0f) : ToolActionSpec
    data class ConvertToPdfOp(val mode: String) : ToolActionSpec
    data class ExportFromPdfOp(val mode: String) : ToolActionSpec
    data class CompressOp(val dpi: Int, val jpegQuality: Int, val mode: String) : ToolActionSpec
    data class StampOp(val mode: String, val defaultText: String = "") : ToolActionSpec
    data class ColorFilterOp(val filterId: String) : ToolActionSpec
    data class PageSizeOp(val widthPt: Int, val heightPt: Int, val mode: String = "FIT") : ToolActionSpec
    data class TemplateOp(val templateId: String) : ToolActionSpec
    data class UtilityOp(val mode: String) : ToolActionSpec
}

data class PdfTool(
    val id: String,
    val number: Int,
    val name: String,
    val shortDesc: String,
    val category: ToolCategory,
    val inputKind: ToolInputKind,
    val action: ToolActionSpec,
    val featured: Boolean = false,
    val badge: String? = null,
    val param1Label: String? = null,
    val defaultParam1: String = "",
    val param2Label: String? = null,
    val defaultParam2: String = ""
)

data class WorkspaceFile(
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val pageCount: Int = 0
)

data class ToolExecutionResult(
    val outputFile: File,
    val mimeType: String,
    val pageCount: Int,
    val originalSizeBytes: Long,
    val outputSizeBytes: Long,
    val summary: String,
    val reportText: String? = null
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}
