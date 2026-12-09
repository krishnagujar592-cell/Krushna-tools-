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

enum class StudioThemePreset(
    val id: String,
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val isDark: Boolean,
    val previewPrimaryHex: Long,
    val previewSecondaryHex: Long,
    val previewBgHex: Long
) {
    MOCHA_SLATE_LIQUID(
        id = "mocha_slate_liquid",
        titleEn = "Grey & Chocolate Glass",
        titleMr = "ग्रे आणि चॉकलेटी लिक्विड ग्लास",
        subtitleEn = "Smoked slate grey & rich roasted chocolate liquid glass",
        subtitleMr = "स्मोक्ड ग्रे आणि रिच चॉकलेटी लिक्विड ग्लास थीम",
        isDark = true,
        previewPrimaryHex = 0xFFC88D5E,
        previewSecondaryHex = 0xFF8C8580,
        previewBgHex = 0xFF141314
    ),
    SILK_COCOA_LIGHT(
        id = "silk_cocoa_light",
        titleEn = "Pearl Grey & Cocoa (Light)",
        titleMr = "पर्ल ग्रे आणि चॉकलेट (लाईट)",
        subtitleEn = "Soft dove grey liquid glass with dark espresso cocoa",
        subtitleMr = "सॉफ्ट ग्रे आणि गडद चॉकलेट लिक्विड ग्लास (लाईट)",
        isDark = false,
        previewPrimaryHex = 0xFF5D3A24,
        previewSecondaryHex = 0xFF7D7774,
        previewBgHex = 0xFFEAE8E6
    ),
    IPHONE_NATURAL_TITANIUM(
        id = "iphone_natural_titanium",
        titleEn = "iPhone Natural Titanium",
        titleMr = "आयफोन नॅचरल टायटॅनियम",
        subtitleEn = "Brushed titanium grey, OLED graphite & iOS blue glass",
        subtitleMr = "ब्रश्ड टायटॅनियम ग्रे, OLED डार्क आणि iOS निळा ग्लास",
        isDark = true,
        previewPrimaryHex = 0xFF0A84FF,
        previewSecondaryHex = 0xFFB8B4AC,
        previewBgHex = 0xFF121214
    ),
    IPHONE_DESERT_TITANIUM(
        id = "iphone_desert_titanium",
        titleEn = "iPhone Desert Titanium",
        titleMr = "आयफोन डेझर्ट टायटॅनियम",
        subtitleEn = "Warm champagne desert gold, bronze & obsidian OLED",
        subtitleMr = "शॅम्पेन गोल्ड, ब्रॉन्झ आणि ऑब्सिडियन iPhone Pro थीम",
        isDark = true,
        previewPrimaryHex = 0xFFD9B896,
        previewSecondaryHex = 0xFFA6896B,
        previewBgHex = 0xFF12100E
    ),
    IPHONE_FROST_LIGHT(
        id = "iphone_frost_light",
        titleEn = "iPhone iOS 26 Frost (Light)",
        titleMr = "आयफोन iOS 26 फ्रॉस्ट (लाईट)",
        subtitleEn = "Pure iOS porcelain light, crystal glass & Apple Blue",
        subtitleMr = "शुद्ध पांढरा iOS 26 फ्रॉस्ट लिक्विड ग्लास आणि Apple Blue",
        isDark = false,
        previewPrimaryHex = 0xFF007AFF,
        previewSecondaryHex = 0xFF5856D6,
        previewBgHex = 0xFFF2F2F7
    ),
    IPHONE_OLED_BLACK(
        id = "iphone_oled_black",
        titleEn = "iPhone OLED Pitch Black",
        titleMr = "आयफोन OLED पिच ब्लॅक",
        subtitleEn = "True pitch-black OLED with electric iOS blue & silver",
        subtitleMr = "शुद्ध काळा OLED स्क्रीन आणि चमकदार iOS निळा ग्लास",
        isDark = true,
        previewPrimaryHex = 0xFF0A84FF,
        previewSecondaryHex = 0xFF5E5CE6,
        previewBgHex = 0xFF000000
    ),
    ROYAL_MIDNIGHT_GOLD(
        id = "royal_midnight_gold",
        titleEn = "Royal Midnight Gold",
        titleMr = "रॉयल मिडनाईट गोल्ड",
        subtitleEn = "Deep sapphire night with champagne gold & cyan glow",
        subtitleMr = "गडद निळा आणि शाही गोल्डन लक्झरी थीम",
        isDark = true,
        previewPrimaryHex = 0xFFF5B942,
        previewSecondaryHex = 0xFF22D3EE,
        previewBgHex = 0xFF060918
    ),
    EMERALD_AURORA(
        id = "emerald_aurora",
        titleEn = "Emerald Aurora",
        titleMr = "एमराल्ड ऑरोरा",
        subtitleEn = "Obsidian emerald with jade neon & mint glass",
        subtitleMr = "गडद हिरवा आणि चमकदार जेड ग्लास थीम",
        isDark = true,
        previewPrimaryHex = 0xFF10E3A2,
        previewSecondaryHex = 0xFF38BDF8,
        previewBgHex = 0xFF051311
    ),
    CYBER_SUNSET_ROSE(
        id = "cyber_sunset_rose",
        titleEn = "Velvet Rose Noir",
        titleMr = "वेल्व्हेट रोझ न्वॉर",
        subtitleEn = "Midnight plum with radiant rose & sunset amber",
        subtitleMr = "गुलाबी-जांभळा आणि सॅनसेट गोल्डन थीम",
        isDark = true,
        previewPrimaryHex = 0xFFFB5B78,
        previewSecondaryHex = 0xFFA855F7,
        previewBgHex = 0xFF0E0718
    ),
    OCEAN_CRYSTAL_LIGHT(
        id = "ocean_crystal_light",
        titleEn = "Ocean Crystal Light",
        titleMr = "ओशन क्रिस्टल (लाईट)",
        subtitleEn = "Crisp glacier frost with royal cobalt & aqua glass",
        subtitleMr = "स्वच्छ निळसर आणि पारदर्शक क्रिस्टल थीम",
        isDark = false,
        previewPrimaryHex = 0xFF1D4ED8,
        previewSecondaryHex = 0xFF0891B2,
        previewBgHex = 0xFFF0F5FC
    ),
    IVORY_ROYAL_LIGHT(
        id = "ivory_royal_light",
        titleEn = "Ivory Royal Gold",
        titleMr = "आयव्हरी रॉयल (लाईट)",
        subtitleEn = "Warm silk ivory with crimson & peacock accents",
        subtitleMr = "उबदार पांढरा आणि रॉयल क्रिमसन थीम",
        isDark = false,
        previewPrimaryHex = 0xFFC9312B,
        previewSecondaryHex = 0xFF0E6B74,
        previewBgHex = 0xFFF7F3EC
    );

    companion object {
        fun fromId(id: String?): StudioThemePreset =
            entries.firstOrNull { it.id == id } ?: MOCHA_SLATE_LIQUID
    }
}

enum class GlassStyle(
    val id: String,
    val labelEn: String,
    val labelMr: String
) {
    LIQUID_IOS("liquid_ios", "Liquid Glass", "लिक्विड ग्लास"),
    FROSTED_MATTE("frosted_matte", "Frosted Blur", "फ्रॉस्टेड ब्लर"),
    CLEAN_SOLID("clean_solid", "iOS Solid", "क्लीन सॉलिड");

    companion object {
        fun fromId(id: String?): GlassStyle = entries.firstOrNull { it.id == id } ?: LIQUID_IOS
    }
}

enum class CornerStyle(
    val id: String,
    val labelEn: String,
    val labelMr: String,
    val radiusDeltaDp: Int
) {
    IPHONE_SQUIRCLE("iphone_squircle", "iPhone Smooth", "आयफोन स्मूथ", 4),
    CLASSIC_ROUNDED("classic_rounded", "Balanced", "बॅलन्स्ड", 0),
    SHARP_STUDIO("sharp_studio", "Crisp", "क्रिस्प", -6);

    companion object {
        fun fromId(id: String?): CornerStyle = entries.firstOrNull { it.id == id } ?: IPHONE_SQUIRCLE
    }
}

enum class TextSizeScale(
    val id: String,
    val labelEn: String,
    val labelMr: String,
    val factor: Float
) {
    COMPACT("compact", "Small", "लहान", 0.92f),
    STANDARD("standard", "Default", "मध्यम", 1.0f),
    LARGE("large", "Large", "मोठा", 1.08f);

    companion object {
        fun fromId(id: String?): TextSizeScale = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class AppearanceConfig(
    val glassStyle: GlassStyle = GlassStyle.LIQUID_IOS,
    val cornerStyle: CornerStyle = CornerStyle.IPHONE_SQUIRCLE,
    val textSizeScale: TextSizeScale = TextSizeScale.STANDARD,
    val showDynamicIsland: Boolean = true,
    val ambientAuraEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

enum class AppLanguage {
    ENGLISH, MARATHI
}
