package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.PdfGraphicsHelpers
import com.example.model.AppLanguage
import com.example.model.SavedMediaItem
import com.example.model.SocialAppsCatalog
import com.example.model.SocialHubTab
import com.example.model.StatusFilter
import com.example.model.StatusMediaItem
import com.example.model.YouTubeVideoInfo
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.SocialMediaHubUiState
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialMediaHubScreen(
    uiState: SocialMediaHubUiState,
    onBack: () -> Unit,
    onSelectTab: (SocialHubTab) -> Unit,
    onUrlChange: (String) -> Unit,
    onStartDownload: () -> Unit,
    onConnectStatusFolder: (Uri) -> Unit,
    onRefreshStatuses: () -> Unit,
    onSelectStatusFilter: (StatusFilter) -> Unit,
    onSaveStatus: (StatusMediaItem) -> Unit,
    onImportPickedMedia: (List<Uri>) -> Unit,
    onSaveToGallery: (SavedMediaItem) -> Unit,
    onDeleteSaved: (SavedMediaItem) -> Unit,
    onClearBanner: () -> Unit,
    onYtUrlChange: (String) -> Unit,
    onInspectYouTubeLink: () -> Unit,
    onOpenUrlInYouTubeToolkit: (String) -> Unit,
    onSaveYtThumbnail: () -> Unit,
    onToggleYtBookmark: () -> Unit,
    onSelectYtBookmark: (YouTubeVideoInfo) -> Unit,
    onRemoveYtBookmark: (String) -> Unit,
    onGenerateYtNotes: (String) -> Unit,
    onExportYtNotesPdf: () -> Unit,
    onPreviewPdf: (File) -> Unit,
    onOpenSocialAppInApp: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    // Zero-permission SAF folder picker for WhatsApp / device status folder
    val statusFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) onConnectStatusFolder(treeUri)
    }

    // Zero-permission Android Photo Picker for importing photos & videos
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) onImportPickedMedia(uris)
    }

    fun launchExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    fun openMediaFile(item: SavedMediaItem) {
        if (!item.file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", item.file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${item.displayName}"))
        }
    }

    fun shareMediaFile(item: SavedMediaItem) {
        if (!item.file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", item.file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${item.displayName}"))
        }
    }

    fun shareStatusUri(item: StatusMediaItem) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType
                putExtra(Intent.EXTRA_STREAM, item.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Status"))
        }
    }

    fun launchWhatsAppStatusTreePicker() {
        val initialHint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
                )
            }.getOrNull()
        } else null
        statusFolderPicker.launch(initialHint)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = glass.glassDockFill),
                title = {
                    Column {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "सोशल मीडिया आणि स्टेटस हब" else "Social & Status Hub",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "WhatsApp स्टेटस • YouTube टूलकिट • सोशल ॲप्स" else "WhatsApp Status • YouTube Toolkit • All Social Apps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("social_hub_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 4-Mode Segmented Tab Bar
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                val tabs = listOf(
                    SocialHubTab.WHATSAPP_STATUS to (if (lang == AppLanguage.MARATHI) "स्टेटस" else "Status"),
                    SocialHubTab.DOWNLOADER to (if (lang == AppLanguage.MARATHI) "सेव्हर" else "Saver"),
                    SocialHubTab.YOUTUBE_TOOLKIT to "YouTube",
                    SocialHubTab.ALL_SOCIAL_APPS to (if (lang == AppLanguage.MARATHI) "ॲप्स" else "Apps")
                )
                tabs.forEachIndexed { idx, (tab, label) ->
                    SegmentedButton(
                        selected = uiState.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        icon = {},
                        modifier = Modifier.testTag("social_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Status Banner
            uiState.bannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                LaunchedEffect(msg) {
                    delay(3500)
                    onClearBanner()
                }
            }

            when (uiState.activeTab) {
                SocialHubTab.WHATSAPP_STATUS -> {
                    WhatsAppStatusTab(
                        uiState = uiState,
                        lang = lang,
                        onConnectFolder = ::launchWhatsAppStatusTreePicker,
                        onRefresh = onRefreshStatuses,
                        onImportFromPicker = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onSelectFilter = onSelectStatusFilter,
                        onSaveStatus = onSaveStatus,
                        onShareStatus = ::shareStatusUri,
                        onOpenSaved = ::openMediaFile,
                        onShareSaved = ::shareMediaFile,
                        onDeleteSaved = onDeleteSaved
                    )
                }

                SocialHubTab.DOWNLOADER -> {
                    DirectDownloaderTab(
                        uiState = uiState,
                        lang = lang,
                        onUrlChange = onUrlChange,
                        onPasteClipboard = {
                            val pasted = clipboard.getText()?.text.orEmpty()
                            if (pasted.isNotBlank()) onUrlChange(pasted)
                        },
                        onStartDownload = onStartDownload,
                        onOpenExternalUrl = ::launchExternalUrl,
                        onOpenUrlInYouTubeToolkit = onOpenUrlInYouTubeToolkit,
                        onOpenMedia = ::openMediaFile,
                        onSaveToGallery = onSaveToGallery,
                        onShareMedia = ::shareMediaFile,
                        onDeleteMedia = onDeleteSaved
                    )
                }

                SocialHubTab.YOUTUBE_TOOLKIT -> {
                    YouTubeToolkitTabContent(
                        uiState = uiState,
                        lang = lang,
                        onUrlChange = onYtUrlChange,
                        onPasteClipboard = {
                            val pasted = clipboard.getText()?.text.orEmpty()
                            if (pasted.isNotBlank()) onYtUrlChange(pasted)
                        },
                        onInspectLink = onInspectYouTubeLink,
                        onSaveHdThumbnail = onSaveYtThumbnail,
                        onToggleBookmark = onToggleYtBookmark,
                        onGenerateAiNotes = onGenerateYtNotes,
                        onExportNotesPdf = onExportYtNotesPdf,
                        onPreviewPdf = onPreviewPdf,
                        onOpenInYouTube = ::launchExternalUrl,
                        onSelectBookmark = onSelectYtBookmark,
                        onRemoveBookmark = onRemoveYtBookmark
                    )
                }

                SocialHubTab.ALL_SOCIAL_APPS -> {
                    AllSocialAppsTab(
                        lang = lang,
                        onLaunchAppInApp = onOpenSocialAppInApp
                    )
                }
            }
        }
    }
}

@Composable
private fun WhatsAppStatusTab(
    uiState: SocialMediaHubUiState,
    lang: AppLanguage,
    onConnectFolder: () -> Unit,
    onRefresh: () -> Unit,
    onImportFromPicker: () -> Unit,
    onSelectFilter: (StatusFilter) -> Unit,
    onSaveStatus: (StatusMediaItem) -> Unit,
    onShareStatus: (StatusMediaItem) -> Unit,
    onOpenSaved: (SavedMediaItem) -> Unit,
    onShareSaved: (SavedMediaItem) -> Unit,
    onDeleteSaved: (SavedMediaItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("whatsapp_status_grid"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentTint = Color(0xFF25D366)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "WhatsApp स्टेटस सेव्हर" else "WhatsApp Status Saver",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.MARATHI) {
                            "१) आधी WhatsApp मध्ये स्टेटस पहा.\n२) खालील 'स्टेटस फोल्डर निवडा' दाबून WhatsApp Media/.Statuses फोल्डरला परवानगी द्या — कोणतीही अतिरिक्त स्टोरेज परवानगी लागत नाही."
                        } else {
                            "1) View the status inside WhatsApp first.\n2) Tap 'Connect Status Folder' and grant access to WhatsApp/Media/.Statuses (uses Android's zero-permission folder picker)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onConnectFolder,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("connect_status_folder_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lang == AppLanguage.MARATHI) "स्टेटस फोल्डर निवडा" else "Connect Folder",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (uiState.connectedFolderUri != null) {
                            FilledTonalButton(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh statuses", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onImportFromPicker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_media_picker_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "गॅलरीतून फोटो / व्हिडिओ सेव्ह करा" else "Import Photos & Videos via Photo Picker"
                        )
                    }
                }
            }
        }

        // Filter Chips
        if (uiState.statusItems.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.statusFilter == StatusFilter.ALL,
                        onClick = { onSelectFilter(StatusFilter.ALL) },
                        label = { Text(if (lang == AppLanguage.MARATHI) "सर्व (${uiState.statusItems.size})" else "All (${uiState.statusItems.size})") }
                    )
                    FilterChip(
                        selected = uiState.statusFilter == StatusFilter.PHOTOS,
                        onClick = { onSelectFilter(StatusFilter.PHOTOS) },
                        label = { Text(if (lang == AppLanguage.MARATHI) "फोटो" else "Photos") }
                    )
                    FilterChip(
                        selected = uiState.statusFilter == StatusFilter.VIDEOS,
                        onClick = { onSelectFilter(StatusFilter.VIDEOS) },
                        label = { Text(if (lang == AppLanguage.MARATHI) "व्हिडिओ" else "Videos") }
                    )
                }
            }
        }

        if (uiState.isScanningStatuses) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.filteredStatuses.isNotEmpty()) {
            items(uiState.filteredStatuses, key = { it.id }) { status ->
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.9f)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = status.uri,
                                contentDescription = status.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (status.isVideo) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xAA000000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Video", tint = Color.White)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { onSaveStatus(status) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (lang == AppLanguage.MARATHI) "सेव्ह" else "Save", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onShareStatus(status) }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Filled.Share, contentDescription = "Share status", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Saved Statuses & Downloads Vault section
        if (uiState.savedMedia.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = if (lang == AppLanguage.MARATHI) "तुमचे सेव्ह केलेले स्टेटस व व्हिडिओ (${uiState.savedMedia.size})" else "Saved Statuses & Media (${uiState.savedMedia.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(uiState.savedMedia, key = { it.file.absolutePath }) { saved ->
                SavedMediaMiniCard(
                    item = saved,
                    onOpen = { onOpenSaved(saved) },
                    onShare = { onShareSaved(saved) },
                    onDelete = { onDeleteSaved(saved) }
                )
            }
        }
    }
}

@Composable
private fun DirectDownloaderTab(
    uiState: SocialMediaHubUiState,
    lang: AppLanguage,
    onUrlChange: (String) -> Unit,
    onPasteClipboard: () -> Unit,
    onStartDownload: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onOpenUrlInYouTubeToolkit: (String) -> Unit,
    onOpenMedia: (SavedMediaItem) -> Unit,
    onSaveToGallery: (SavedMediaItem) -> Unit,
    onShareMedia: (SavedMediaItem) -> Unit,
    onDeleteMedia: (SavedMediaItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("direct_downloader_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentTint = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "थेट व्हिडिओ व मीडिया डाउनलोडर" else "Direct Video & Media Downloader",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.MARATHI) {
                            "कोणतीही थेट व्हिडिओ, ऑडिओ, फोटो किंवा PDF लिंक (MP4, WebM, JPG, MP3, PDF) पेस्ट करा आणि थेट गॅलरीमध्ये डाउनलोड करा."
                        } else {
                            "Paste any direct video, audio, photo, or PDF link (MP4, WebM, MOV, JPG, MP3, PDF) to download directly into your Gallery & Vault."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = uiState.urlInput,
                        onValueChange = onUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_url_input"),
                        placeholder = { Text("https://example.com/video.mp4") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            IconButton(onClick = onPasteClipboard) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste link")
                            }
                        }
                    )

                    if (uiState.isDownloading) {
                        LinearProgressIndicator(
                            progress = { if (uiState.downloadProgress > 0f) uiState.downloadProgress else 0.15f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = onStartDownload,
                        enabled = uiState.urlInput.isNotBlank() && !uiState.isDownloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_direct_download_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isDownloading) {
                                if (lang == AppLanguage.MARATHI) "डाउनलोड होत आहे…" else "Downloading…"
                            } else {
                                if (lang == AppLanguage.MARATHI) "व्हिडिओ / मीडिया डाउनलोड करा" else "Download Media"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Transparent Play-Policy Notice if user pasted a protected social platform page link
                    val platform = uiState.protectedNoticePlatform
                    val noticeUrl = uiState.protectedNoticeUrl
                    if (platform != null && noticeUrl != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (lang == AppLanguage.MARATHI) {
                                            "$platform वरील संरक्षित व्हिडिओ थेट डाउनलोड करणे Google Play व कॉपीराइट नियमांनुसार प्रतिबंधित आहे."
                                        } else {
                                            "Downloading protected $platform streams is restricted by Google Play & platform policies."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = if (lang == AppLanguage.MARATHI) {
                                        "तुम्ही हा व्हिडिओ थेट $platform ॲपमध्ये उघडून सेव्ह करू शकता किंवा कोणतीही थेट MP4/मीडिया लिंक पेस्ट करू शकता."
                                    } else {
                                        "Open it directly in $platform using its built-in save feature, or paste a direct public .mp4 / media URL."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (platform.equals("YouTube", ignoreCase = true)) {
                                    Button(
                                        onClick = { onOpenUrlInYouTubeToolkit(noticeUrl) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_in_yt_toolkit_btn")
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.MARATHI) {
                                                "YouTube टूलकिटमध्ये उघडा (HD थंबनेल व AI नोट्स PDF)"
                                            } else {
                                                "Open in YouTube Toolkit (HD Thumbnail & AI Notes PDF)"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onOpenExternalUrl(noticeUrl) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (lang == AppLanguage.MARATHI) "$platform मध्ये उघडा" else "Open in $platform")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.savedMedia.isEmpty()) {
            item {
                StudioEmptyState(
                    icon = Icons.Filled.Videocam,
                    title = if (lang == AppLanguage.MARATHI) "अजून डाउनलोड केलेले व्हिडिओ नाहीत" else "No Downloaded Media Yet",
                    description = if (lang == AppLanguage.MARATHI) {
                        "वर थेट व्हिडिओ/फोटो लिंक पेस्ट करा किंवा स्टेटस सेव्हर टॅबमधून स्टेटस सेव्ह करा."
                    } else {
                        "Paste any direct media link above or save statuses from the Status tab."
                    }
                )
            }
        } else {
            item {
                Text(
                    text = if (lang == AppLanguage.MARATHI) "डाउनलोड केलेले व्हिडिओ व फाईल्स (${uiState.savedMedia.size})" else "Downloaded Videos & Media (${uiState.savedMedia.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(uiState.savedMedia, key = { it.file.absolutePath }) { item ->
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.isVideo) Icons.Filled.PlayArrow else Icons.Filled.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${PdfGraphicsHelpers.formatBytes(item.sizeBytes)} • ${item.sourceLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onOpenMedia(item) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Open media")
                        }
                        IconButton(onClick = { onSaveToGallery(item) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.Download, contentDescription = "Save to gallery")
                        }
                        IconButton(onClick = { onShareMedia(item) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.Share, contentDescription = "Share media")
                        }
                        IconButton(onClick = { onDeleteMedia(item) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllSocialAppsTab(
    lang: AppLanguage,
    onLaunchAppInApp: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("all_social_apps_grid"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "सर्व सोशल ॲप्स — ॲपमध्येच वापरा" else "All Social Apps — Use Inside App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.MARATHI) "Instagram, Facebook, Telegram, Snapchat, WhatsApp थेट या ॲपमध्ये उघडा" else "Open Instagram, Facebook, Telegram, Snapchat & WhatsApp directly inside this app",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(SocialAppsCatalog.allApps, key = { it.id }) { app ->
            val accent = Color(app.accentHex)
            LuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("social_app_${app.id}"),
                cornerRadius = 20.dp,
                accentTint = accent,
                onClick = { onLaunchAppInApp(app.id) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.badge,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.MARATHI) "उघडा" else "Open",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) app.subtitleMr else app.subtitleEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMediaMiniCard(
    item: SavedMediaItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onOpen
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (item.isImage) {
                    AsyncImage(
                        model = item.file,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play video",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = PdfGraphicsHelpers.formatBytes(item.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row {
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
