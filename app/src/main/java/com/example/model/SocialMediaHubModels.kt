package com.example.model

import android.net.Uri
import java.io.File

enum class SocialHubTab {
    DOWNLOADER,
    WHATSAPP_STATUS,
    YOUTUBE_TOOLKIT,
    ALL_SOCIAL_APPS
}

enum class StatusFilter {
    ALL,
    PHOTOS,
    VIDEOS
}

data class SocialAppItem(
    val id: String,
    val name: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val webUrl: String,
    val accentHex: Long,
    val badge: String,
    val preferDesktopMode: Boolean = false
)

data class SavedMediaItem(
    val file: File,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val sourceLabel: String
) {
    val isVideo: Boolean get() = mimeType.startsWith("video/")
    val isImage: Boolean get() = mimeType.startsWith("image/")
}

data class StatusMediaItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedAt: Long
) {
    val isVideo: Boolean get() = mimeType.startsWith("video/")
    val isImage: Boolean get() = mimeType.startsWith("image/")
}

data class YouTubeVideoInfo(
    val videoId: String,
    val originalUrl: String,
    val title: String,
    val authorName: String,
    val hdThumbnailUrl: String,
    val fallbackThumbnailUrl: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

object SocialAppsCatalog {
    val allApps: List<SocialAppItem> = listOf(
        SocialAppItem(
            id = "instagram",
            name = "Instagram",
            subtitleEn = "Reels, Stories & DM",
            subtitleMr = "रील्स, स्टोरीज आणि DM",
            webUrl = "https://www.instagram.com/",
            accentHex = 0xFFE1306CL,
            badge = "IG",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "facebook",
            name = "Facebook",
            subtitleEn = "Feed, Reels & Chats",
            subtitleMr = "फीड, रील्स आणि चॅट्स",
            webUrl = "https://m.facebook.com/",
            accentHex = 0xFF1877F2L,
            badge = "FB",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "telegram",
            name = "Telegram",
            subtitleEn = "Chats, Channels & Files",
            subtitleMr = "चॅट्स, चॅनेल्स व फाईल्स",
            webUrl = "https://web.telegram.org/k/",
            accentHex = 0xFF229ED9L,
            badge = "TG",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "snapchat",
            name = "Snapchat",
            subtitleEn = "Snaps, Chat & Spotlight",
            subtitleMr = "स्नॅप्स, चॅट आणि स्पॉटलाइट",
            webUrl = "https://web.snapchat.com/",
            accentHex = 0xFFEAB308L,
            badge = "SC",
            preferDesktopMode = true
        ),
        SocialAppItem(
            id = "whatsapp",
            name = "WhatsApp",
            subtitleEn = "WhatsApp Web Chats",
            subtitleMr = "व्हॉट्सॲप वेब चॅट्स",
            webUrl = "https://web.whatsapp.com/",
            accentHex = 0xFF25D366L,
            badge = "WA",
            preferDesktopMode = true
        ),
        SocialAppItem(
            id = "youtube",
            name = "YouTube",
            subtitleEn = "Videos & Shorts",
            subtitleMr = "व्हिडिओ आणि शॉर्ट्स",
            webUrl = "https://m.youtube.com/",
            accentHex = 0xFFFF0000L,
            badge = "YT",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "x_twitter",
            name = "X (Twitter)",
            subtitleEn = "Posts & Clips",
            subtitleMr = "पोस्ट्स आणि क्लिप्स",
            webUrl = "https://x.com/",
            accentHex = 0xFF14171AL,
            badge = "X",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "linkedin",
            name = "LinkedIn",
            subtitleEn = "Career & Posts",
            subtitleMr = "करिअर आणि पोस्ट्स",
            webUrl = "https://www.linkedin.com/",
            accentHex = 0xFF0A66C2L,
            badge = "IN",
            preferDesktopMode = false
        ),
        SocialAppItem(
            id = "pinterest",
            name = "Pinterest",
            subtitleEn = "Pins & Ideas",
            subtitleMr = "पिन्स आणि आयडियाज",
            webUrl = "https://www.pinterest.com/",
            accentHex = 0xFFE60023L,
            badge = "PI",
            preferDesktopMode = false
        )
    )

    val featuredInAppIds = listOf("instagram", "facebook", "telegram", "snapchat", "whatsapp")

    val featuredInAppSocials: List<SocialAppItem>
        get() = featuredInAppIds.mapNotNull { id -> allApps.firstOrNull { it.id == id } }

    fun findById(id: String): SocialAppItem =
        allApps.firstOrNull { it.id == id } ?: allApps.first()
}
