package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AppLanguage
import com.example.model.YouTubeVideoInfo
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.StudioEmptyState
import com.example.viewmodel.SocialMediaHubUiState
import java.io.File

private val YouTubeRed = Color(0xFFFF0033)

@Composable
fun YouTubeToolkitTabContent(
    uiState: SocialMediaHubUiState,
    lang: AppLanguage,
    onUrlChange: (String) -> Unit,
    onPasteClipboard: () -> Unit,
    onInspectLink: () -> Unit,
    onSaveHdThumbnail: () -> Unit,
    onToggleBookmark: () -> Unit,
    onGenerateAiNotes: (String) -> Unit,
    onExportNotesPdf: () -> Unit,
    onPreviewPdf: (File) -> Unit,
    onOpenInYouTube: (String) -> Unit,
    onSelectBookmark: (YouTubeVideoInfo) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val isMr = lang == AppLanguage.MARATHI

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("youtube_toolkit_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Link Inspector Card
        item {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentTint = YouTubeRed
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(YouTubeRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleFilled,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMr) "YouTube टूलकिट प्रो" else "YouTube Toolkit Pro",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isMr) {
                                    "HD थंबनेल सेव्हर • Watch-Later बुकमार्क्स • AI स्टडी नोट्स PDF"
                                } else {
                                    "HD Thumbnail Saver • Watch-Later Bookmarks • AI Study Notes PDF"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.ytUrlInput,
                        onValueChange = onUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_url_input"),
                        placeholder = {
                            Text(
                                if (isMr) "YouTube किंवा Shorts लिंक पेस्ट करा..."
                                else "Paste YouTube or Shorts link..."
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = onPasteClipboard,
                                modifier = Modifier.testTag("yt_paste_btn")
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste YouTube link")
                            }
                        }
                    )

                    Button(
                        onClick = onInspectLink,
                        enabled = uiState.ytUrlInput.isNotBlank() && !uiState.ytInspecting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("yt_inspect_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed)
                    ) {
                        if (uiState.ytInspecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isMr) "माहिती तपासत आहे…" else "Loading Video Info…")
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isMr) "व्हिडिओ माहिती लोड करा" else "Load Video Toolkit",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Active Loaded YouTube Video Card
        val activeVideo = uiState.ytActiveVideo
        if (activeVideo != null) {
            item(key = "active_yt_${activeVideo.videoId}") {
                ActiveYouTubeVideoCard(
                    video = activeVideo,
                    isMr = isMr,
                    isBookmarked = uiState.isActiveYtBookmarked,
                    isSavingThumb = uiState.ytSavingThumbnail,
                    isGeneratingNotes = uiState.ytGeneratingNotes,
                    onSaveThumbnail = onSaveHdThumbnail,
                    onToggleBookmark = onToggleBookmark,
                    onGenerateNotes = {
                        onGenerateAiNotes(if (isMr) "Marathi" else "English")
                    },
                    onOpenOfficialYouTube = { onOpenInYouTube(activeVideo.originalUrl) }
                )
            }
        }

        // 3. AI Study Notes & PDF Export Card
        if (activeVideo != null && (uiState.ytGeneratingNotes || uiState.ytNotesText.isNotBlank())) {
            item(key = "yt_ai_notes") {
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    accentTint = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isMr) "AI स्टडी नोट्स व गाईड" else "AI Study Notes & Guide",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (uiState.ytGeneratingNotes) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = if (isMr) "AI नोट्स तयार करत आहे…" else "Generating structured notes…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (uiState.ytNotesText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = uiState.ytNotesText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportNotesPdf,
                                    enabled = !uiState.ytGeneratingNotes && !uiState.ytExportingPdf,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("yt_export_notes_pdf_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (uiState.ytExportingPdf) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isMr) "नोट्स PDF सेव्ह करा" else "Save Notes as PDF",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                uiState.ytExportedNotesPdf?.let { pdfFile ->
                                    FilledTonalButton(
                                        onClick = { onPreviewPdf(pdfFile) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("yt_preview_notes_pdf_btn"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Filled.Visibility, contentDescription = "Preview PDF", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isMr) "पहा" else "View")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Watch-Later Bookmarks List
        item {
            Text(
                text = if (isMr) "Watch-Later बुकमार्क्स (${uiState.ytBookmarks.size})" else "Watch-Later Bookmarks (${uiState.ytBookmarks.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.ytBookmarks.isEmpty()) {
            item {
                StudioEmptyState(
                    icon = Icons.Filled.BookmarkBorder,
                    title = if (isMr) "अजून बुकमार्क्स नाहीत" else "No Watch-Later Bookmarks Yet",
                    description = if (isMr) {
                        "कोणतीही YouTube किंवा Shorts लिंक वर पेस्ट करा — HD थंबनेल सेव्ह करा, Watch-Later बुकमार्क जोडा किंवा AI नोट्सची PDF तयार करा."
                    } else {
                        "Paste any YouTube or Shorts link above to save HD thumbnails, bookmark videos for later, or export AI study notes to PDF."
                    }
                )
            }
        } else {
            items(uiState.ytBookmarks, key = { it.videoId }) { bookmark ->
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    onClick = { onSelectBookmark(bookmark) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = bookmark.fallbackThumbnailUrl,
                            contentDescription = bookmark.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(88.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bookmark.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = bookmark.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onOpenInYouTube(bookmark.originalUrl) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open in YouTube",
                                tint = YouTubeRed
                            )
                        }
                        IconButton(
                            onClick = { onRemoveBookmark(bookmark.videoId) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove bookmark",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveYouTubeVideoCard(
    video: YouTubeVideoInfo,
    isMr: Boolean,
    isBookmarked: Boolean,
    isSavingThumb: Boolean,
    isGeneratingNotes: Boolean,
    onSaveThumbnail: () -> Unit,
    onToggleBookmark: () -> Unit,
    onGenerateNotes: () -> Unit,
    onOpenOfficialYouTube: () -> Unit
) {
    var useFallbackThumb by remember(video.videoId) { mutableStateOf(false) }

    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTint = YouTubeRed
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = if (useFallbackThumb) video.fallbackThumbnailUrl else video.hdThumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    onError = { if (!useFallbackThumb) useFallbackThumb = true },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.authorName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Row 1: Save HD Thumbnail + Bookmark
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSaveThumbnail,
                        enabled = !isSavingThumb,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("yt_save_thumb_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isSavingThumb) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMr) "HD थंबनेल" else "HD Thumbnail",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("yt_bookmark_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBookmarked) {
                                if (isMr) "सेव्ह आहे" else "Bookmarked"
                            } else {
                                if (isMr) "बुकमार्क" else "Watch Later"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Row 2: AI Study Notes + Open in Official YouTube App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onGenerateNotes,
                        enabled = !isGeneratingNotes,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("yt_ai_notes_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isMr) "AI स्टडी नोट्स" else "AI Study Notes",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenOfficialYouTube,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("yt_open_official_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = YouTubeRed,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isMr) "YouTube ॲप" else "YouTube App",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
