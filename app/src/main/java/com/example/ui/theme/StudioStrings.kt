package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage
import com.example.model.ToolCategory

@Immutable
data class StudioStrings(
    val languageCodeLabel: String,
    val welcomeGreeting: String,
    val appTitle: String,
    val heroSubtitle: String,
    val studioBadge: String,
    val statTools: String,
    val statVault: String,
    val statPinned: String,
    val spotlightAiTitle: String,
    val spotlightAiSub: String,
    val spotlightEditorTitle: String,
    val spotlightEditorSub: String,
    val spotlightSocialTitle: String,
    val spotlightSocialSub: String,
    val spotlightMediaEditorTitle: String,
    val spotlightMediaEditorSub: String,
    val spotlightTransferTitle: String,
    val spotlightTransferSub: String,
    val spotlightQuickTitle: String,
    val spotlightQuickSub: String,
    val navStudio: String,
    val navAi: String,
    val navSuites: String,
    val navFavorites: String,
    val navVault: String,
    val searchPlaceholder: String,
    val allToolsChip: String,
    val popularToolsHeader: String,
    val recentToolsHeader: String,
    val suitesHeader: String,
    val suitesSubtitle: String,
    val favoritesHeader: String,
    val favoritesEmptyTitle: String,
    val favoritesEmptyDesc: String,
    val vaultHeader: String,
    val vaultEmptyTitle: String,
    val vaultEmptyDesc: String,
    val quickActionsTitle: String,
    val quickActionsSub: String,
    val quickMerge: String,
    val quickPhotos: String,
    val quickCompress: String,
    val quickDarkMode: String,
    val quickGemini: String,
    val quickTextEditor: String,
    val quickSocialHub: String,
    val quickMediaEditor: String,
    val quickPhoneTransfer: String,
    val aiTitle: String,
    val aiSubtitle: String,
    val aiAnalyzeBtn: String,
    val aiDraftBtn: String,
    val aiTranslateBtn: String,
    val runToolPrefix: String,
    val pickPdf: String,
    val pickPdfs: String,
    val pickPhotos: String,
    val useSamplePdf: String,
    val previewLabel: String,
    val saveLabel: String,
    val shareLabel: String,
    val scanWithAiLabel: String,
    val editPdfLabel: String,
    val noMatchesTitle: String,
    val noMatchesDesc: String
) {
    fun categoryShortTitle(cat: ToolCategory, lang: AppLanguage): String {
        if (lang == AppLanguage.ENGLISH) return cat.shortTitle
        return when (cat) {
            ToolCategory.ORGANIZE -> "पेजेस"
            ToolCategory.GEOMETRY -> "रोटेट"
            ToolCategory.CONVERT_TO_PDF -> "PDF बनवा"
            ToolCategory.CONVERT_FROM_PDF -> "एक्सपोर्ट"
            ToolCategory.COMPRESS -> "कॉम्प्रेस"
            ToolCategory.EDIT_STAMP -> "स्टॅम्प"
            ToolCategory.COLOR_FILTERS -> "फिल्टर्स"
            ToolCategory.PAGE_SIZES -> "प्रिंट साईझ"
            ToolCategory.TEMPLATES -> "टेम्पलेट्स"
            ToolCategory.UTILITIES -> "युटिलिटीज"
        }
    }

    fun categoryFullTitle(cat: ToolCategory, lang: AppLanguage): String {
        if (lang == AppLanguage.ENGLISH) return cat.title
        return when (cat) {
            ToolCategory.ORGANIZE -> "पेज व्यवस्था (Organize)"
            ToolCategory.GEOMETRY -> "रोटेट व आकार (Geometry)"
            ToolCategory.CONVERT_TO_PDF -> "PDF तयार करा (To PDF)"
            ToolCategory.CONVERT_FROM_PDF -> "PDF मधून एक्सपोर्ट"
            ToolCategory.COMPRESS -> "साईझ कमी करा (Compress)"
            ToolCategory.EDIT_STAMP -> "वॉटरमार्क व स्टॅम्प"
            ToolCategory.COLOR_FILTERS -> "रंग व डार्क मोड फिल्टर्स"
            ToolCategory.PAGE_SIZES -> "पेज साईझ व प्रिंट स्टुडिओ"
            ToolCategory.TEMPLATES -> "प्लॅनर व बिझनेस फॉर्म्स"
            ToolCategory.UTILITIES -> "तपासणी, QR व सुरक्षा"
        }
    }
}

val EnglishStudioStrings = StudioStrings(
    languageCodeLabel = "मराठी",
    welcomeGreeting = "Namaskar • Luxury PDF Studio",
    appTitle = "PDF Krushna Tools",
    heroSubtitle = "200 precision offline PDF tools & Gemini AI intelligence in frosted studio glass.",
    studioBadge = "200 TOOLS READY",
    statTools = "PDF Tools",
    statVault = "Vault Files",
    statPinned = "Pinned",
    spotlightAiTitle = "AI PDF Scanner",
    spotlightAiSub = "Scan & explain details",
    spotlightEditorTitle = "PDF Text Editor",
    spotlightEditorSub = "Edit text, sign & stamp",
    spotlightSocialTitle = "Social & Status Hub",
    spotlightSocialSub = "Status & Video Saver",
    spotlightMediaEditorTitle = "Media Editor Pro",
    spotlightMediaEditorSub = "Photo, Video & Audio tools",
    spotlightTransferTitle = "Phone-to-Phone Transfer",
    spotlightTransferSub = "Fast Wi-Fi & Hotspot file drop between 2 phones",
    spotlightQuickTitle = "Photos to PDF",
    spotlightQuickSub = "Instant multi-page gallery pack",
    navStudio = "Studio",
    navAi = "AI Scan",
    navSuites = "Suites",
    navFavorites = "Pinned",
    navVault = "Vault",
    searchPlaceholder = "Search 200 PDF tools (merge, dark, QR…)",
    allToolsChip = "All 200",
    popularToolsHeader = "Popular Quick Tools",
    recentToolsHeader = "Recently Used",
    suitesHeader = "10 Luxury Tool Suites",
    suitesSubtitle = "10 specialized suites × 20 working tools = 200 precision PDF tools.",
    favoritesHeader = "Pinned Studio Tools",
    favoritesEmptyTitle = "No Pinned Tools Yet",
    favoritesEmptyDesc = "Tap the star on any of the 200 tools to keep your daily workflow one tap away.",
    vaultHeader = "Output Vault",
    vaultEmptyTitle = "Your Output Vault is Empty",
    vaultEmptyDesc = "Run any tool and your generated PDFs, image packs, and reports will appear here.",
    quickActionsTitle = "Quick Studio Actions",
    quickActionsSub = "Jump straight into your most-used PDF & AI workflows",
    quickMerge = "Merge PDFs",
    quickPhotos = "Photos to PDF",
    quickCompress = "Extreme Compress",
    quickDarkMode = "Dark Mode Reader PDF",
    quickGemini = "AI PDF Scanner (All Details)",
    quickTextEditor = "PDF Text Editor Pro",
    quickSocialHub = "Social Hub & WhatsApp Status Saver",
    quickMediaEditor = "Photo, Video & Audio Editor Pro",
    quickPhoneTransfer = "Phone-to-Phone File Transfer",
    aiTitle = "AI PDF Scanner & Assistant",
    aiSubtitle = "Deep-scan PDF pages to extract every detail, dates, amounts & page breakdown, or ask AI anything.",
    aiAnalyzeBtn = "Scan PDF & Get All Details",
    aiDraftBtn = "Generate Draft with AI",
    aiTranslateBtn = "Translate PDF",
    runToolPrefix = "Run",
    pickPdf = "Select PDF",
    pickPdfs = "Select PDFs",
    pickPhotos = "Select Photos",
    useSamplePdf = "Sample PDF",
    previewLabel = "Preview",
    saveLabel = "Save",
    shareLabel = "Share",
    scanWithAiLabel = "AI Scan",
    editPdfLabel = "Edit Text",
    noMatchesTitle = "No matching tools",
    noMatchesDesc = "Try merge, split, compress, dark mode, invoice, QR, or A4."
)

val MarathiStudioStrings = StudioStrings(
    languageCodeLabel = "EN",
    welcomeGreeting = "नमस्कार • लक्झरी PDF स्टुडिओ",
    appTitle = "PDF Krushna Tools",
    heroSubtitle = "२०० ऑफलाइन PDF टूल्स आणि Gemini AI — आता आकर्षक लक्झरी ग्लास डिझाइनमध्ये.",
    studioBadge = "२०० टूल्स तयार",
    statTools = "PDF टूल्स",
    statVault = "सेव्ह फाईल्स",
    statPinned = "आवडते",
    spotlightAiTitle = "AI PDF स्कॅनर",
    spotlightAiSub = "संपूर्ण माहिती स्कॅन करा",
    spotlightEditorTitle = "PDF टेक्स्ट एडिटर",
    spotlightEditorSub = "मजकूर बदला, सही व स्टॅम्प",
    spotlightSocialTitle = "सोशल आणि स्टेटस हब",
    spotlightSocialSub = "स्टेटस व व्हिडिओ सेव्हर",
    spotlightMediaEditorTitle = "मीडिया एडिटर प्रो",
    spotlightMediaEditorSub = "फोटो, व्हिडिओ व ऑडिओ टूल्स",
    spotlightTransferTitle = "फोन-टू-फोन फाईल ट्रान्सफर",
    spotlightTransferSub = "दोन्ही फोनमध्ये सुपर-फास्ट Wi-Fi फाईल शेअर करा",
    spotlightQuickTitle = "फोटो पासून PDF",
    spotlightQuickSub = "गॅलरी फोटोंची झटपट PDF बनवा",
    navStudio = "स्टुडिओ",
    navAi = "AI स्कॅन",
    navSuites = "श्रेण्या",
    navFavorites = "आवडते",
    navVault = "फाईल्स",
    searchPlaceholder = "२०० PDF टूल्स शोधा (merge, compress, QR…)",
    allToolsChip = "सर्व २००",
    popularToolsHeader = "लोकप्रिय टूल्स",
    recentToolsHeader = "नुकतेच वापरलेले",
    suitesHeader = "१० PDF टूल श्रेण्या",
    suitesSubtitle = "१० खास विभाग × २० कार्यरत टूल्स = संपूर्ण २०० PDF टूल्स.",
    favoritesHeader = "आवडती स्टुडिओ टूल्स",
    favoritesEmptyTitle = "अजून आवडती टूल्स नाहीत",
    favoritesEmptyDesc = "कोणत्याही टूलवरील स्टार आयकॉनवर टॅप करून ते इथे पिन करा.",
    vaultHeader = "तुमच्या तयार फाईल्स",
    vaultEmptyTitle = "अजून कोणतीही फाईल तयार नाही",
    vaultEmptyDesc = "कोणतेही PDF टूल चालवा — तयार झालेले PDF, फोटो आणि रिपोर्ट्स इथे दिसतील.",
    quickActionsTitle = "झटपट PDF शॉर्टकट्स",
    quickActionsSub = "सगळ्यात जास्त लागणारी कामे एका टॅपमध्ये सुरू करा",
    quickMerge = "PDF एकत्र करा (Merge)",
    quickPhotos = "फोटो पासून PDF बनवा",
    quickCompress = "PDF साईझ कमी करा",
    quickDarkMode = "डार्क मोड PDF",
    quickGemini = "AI PDF स्कॅनर (संपूर्ण माहिती)",
    quickTextEditor = "PDF टेक्स्ट एडिटर प्रो",
    quickSocialHub = "सोशल हब आणि WhatsApp स्टेटस सेव्हर",
    quickMediaEditor = "फोटो, व्हिडिओ व ऑडिओ एडिटर प्रो",
    quickPhoneTransfer = "फोन-टू-फोन फाईल ट्रान्सफर",
    aiTitle = "AI PDF स्कॅनर आणि असिस्टंट",
    aiSubtitle = "कोणताही PDF स्कॅन करा — तारीख, रक्कम, प्रत्येक पानाची संपूर्ण माहिती मिळवा आणि AI ला प्रश्न विचारा.",
    aiAnalyzeBtn = "AI ने PDF स्कॅन करा (सर्व माहिती)",
    aiDraftBtn = "AI ने डॉक्युमेंट लिहा",
    aiTranslateBtn = "PDF भाषांतर करा",
    runToolPrefix = "चालवा:",
    pickPdf = "PDF निवडा",
    pickPdfs = "PDFs निवडा",
    pickPhotos = "फोटो निवडा",
    useSamplePdf = "सॅम्पल PDF",
    previewLabel = "पहा",
    saveLabel = "सेव्ह",
    shareLabel = "शेअर",
    scanWithAiLabel = "AI स्कॅन",
    editPdfLabel = "टेक्स्ट एडिट",
    noMatchesTitle = "कोणतेही टूल सापडले नाही",
    noMatchesDesc = "merge, split, compress, dark mode, invoice किंवा QR शोधून पहा."
)

fun stringsForLanguage(language: AppLanguage): StudioStrings =
    if (language == AppLanguage.MARATHI) MarathiStudioStrings else EnglishStudioStrings

val LocalStudioStrings = staticCompositionLocalOf { EnglishStudioStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
