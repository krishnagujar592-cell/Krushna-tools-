package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiPdfRepository
import com.example.data.DirectDownloadResult
import com.example.data.SocialMediaRepository
import com.example.data.YouTubeToolkitRepository
import com.example.model.SavedMediaItem
import com.example.model.SocialHubTab
import com.example.model.StatusFilter
import com.example.model.StatusMediaItem
import com.example.model.YouTubeVideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SocialMediaHubUiState(
    val activeTab: SocialHubTab = SocialHubTab.WHATSAPP_STATUS,
    val urlInput: String = "",
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val protectedNoticePlatform: String? = null,
    val protectedNoticeUrl: String? = null,
    val savedMedia: List<SavedMediaItem> = emptyList(),
    val connectedFolderUri: Uri? = null,
    val statusItems: List<StatusMediaItem> = emptyList(),
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val isScanningStatuses: Boolean = false,
    val bannerMessage: String? = null,
    // Policy-compliant YouTube Toolkit state
    val ytUrlInput: String = "",
    val ytInspecting: Boolean = false,
    val ytActiveVideo: YouTubeVideoInfo? = null,
    val ytSavingThumbnail: Boolean = false,
    val ytGeneratingNotes: Boolean = false,
    val ytNotesText: String = "",
    val ytExportingPdf: Boolean = false,
    val ytExportedNotesPdf: File? = null,
    val ytBookmarks: List<YouTubeVideoInfo> = emptyList()
) {
    val filteredStatuses: List<StatusMediaItem>
        get() = when (statusFilter) {
            StatusFilter.ALL -> statusItems
            StatusFilter.PHOTOS -> statusItems.filter { it.isImage }
            StatusFilter.VIDEOS -> statusItems.filter { it.isVideo }
        }

    val isActiveYtBookmarked: Boolean
        get() = ytActiveVideo?.let { active ->
            ytBookmarks.any { it.videoId == active.videoId }
        } == true
}

class SocialMediaHubViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("krushna_social_hub", Context.MODE_PRIVATE)
    private val keyStatusTreeUri = "saf_status_tree_uri"
    private val geminiRepo = GeminiPdfRepository()

    private val _uiState = MutableStateFlow(SocialMediaHubUiState())
    val uiState: StateFlow<SocialMediaHubUiState> = _uiState.asStateFlow()

    init {
        refreshSavedMedia()
        restoreConnectedStatusFolder()
        _uiState.update { it.copy(ytBookmarks = YouTubeToolkitRepository.loadBookmarks(prefs)) }
    }

    fun selectTab(tab: SocialHubTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateUrlInput(url: String) {
        _uiState.update {
            it.copy(
                urlInput = url,
                protectedNoticePlatform = null,
                protectedNoticeUrl = null
            )
        }
    }

    fun setStatusFilter(filter: StatusFilter) {
        _uiState.update { it.copy(statusFilter = filter) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun refreshSavedMedia() {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                SocialMediaRepository.listSavedMedia(getApplication())
            }
            _uiState.update { it.copy(savedMedia = items) }
        }
    }

    fun startDirectDownload() {
        val url = _uiState.value.urlInput.trim()
        if (url.isBlank() || _uiState.value.isDownloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    protectedNoticePlatform = null,
                    protectedNoticeUrl = null,
                    bannerMessage = null
                )
            }
            val res = SocialMediaRepository.downloadDirectMediaUrl(
                context = getApplication(),
                rawUrl = url,
                onProgress = { p ->
                    _uiState.update { it.copy(downloadProgress = p) }
                }
            )
            when (res) {
                is DirectDownloadResult.Success -> {
                    // Also export to public Gallery / Downloads on Android 10+
                    SocialMediaRepository.exportSavedFileToGallery(getApplication(), res.item)
                    refreshSavedMedia()
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            urlInput = "",
                            bannerMessage = "Downloaded & saved: ${res.item.displayName}"
                        )
                    }
                }
                is DirectDownloadResult.ProtectedPlatformNotice -> {
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 0f,
                            protectedNoticePlatform = res.platformName,
                            protectedNoticeUrl = res.originalUrl
                        )
                    }
                }
                is DirectDownloadResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 0f,
                            bannerMessage = res.message
                        )
                    }
                }
            }
        }
    }

    // ─── Policy-Compliant YouTube Toolkit ─────────────────────────────────────

    fun updateYtUrlInput(url: String) {
        _uiState.update { it.copy(ytUrlInput = url) }
    }

    fun inspectYouTubeLink(urlOverride: String? = null, switchToTab: Boolean = false) {
        val targetUrl = (urlOverride ?: _uiState.value.ytUrlInput).trim()
        if (targetUrl.isBlank() || _uiState.value.ytInspecting) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeTab = if (switchToTab) SocialHubTab.YOUTUBE_TOOLKIT else it.activeTab,
                    ytUrlInput = targetUrl,
                    ytInspecting = true,
                    bannerMessage = null
                )
            }
            val res = YouTubeToolkitRepository.fetchVideoMetadata(targetUrl)
            res.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        ytInspecting = false,
                        ytActiveVideo = info,
                        ytNotesText = "",
                        ytExportedNotesPdf = null,
                        bannerMessage = "Loaded video: ${info.title}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        ytInspecting = false,
                        bannerMessage = err.message ?: "Please paste a valid YouTube link."
                    )
                }
            }
        }
    }

    fun saveActiveYtThumbnail() {
        val video = _uiState.value.ytActiveVideo ?: return
        if (_uiState.value.ytSavingThumbnail) return
        viewModelScope.launch {
            _uiState.update { it.copy(ytSavingThumbnail = true) }
            val res = YouTubeToolkitRepository.saveHdThumbnailToGallery(getApplication(), video)
            res.onSuccess { saved ->
                refreshSavedMedia()
                _uiState.update {
                    it.copy(
                        ytSavingThumbnail = false,
                        bannerMessage = "HD Thumbnail saved to Gallery: ${saved.displayName}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        ytSavingThumbnail = false,
                        bannerMessage = err.message ?: "Could not save HD thumbnail."
                    )
                }
            }
        }
    }

    fun toggleBookmarkActiveYt() {
        val video = _uiState.value.ytActiveVideo ?: return
        val current = _uiState.value.ytBookmarks
        val exists = current.any { it.videoId == video.videoId }
        val updated = if (exists) {
            current.filterNot { it.videoId == video.videoId }
        } else {
            listOf(video.copy(savedAtMillis = System.currentTimeMillis())) + current
        }
        YouTubeToolkitRepository.saveBookmarks(prefs, updated)
        _uiState.update {
            it.copy(
                ytBookmarks = updated,
                bannerMessage = if (exists) "Removed from Watch-Later Bookmarks" else "Saved to Watch-Later Bookmarks"
            )
        }
    }

    fun removeYtBookmark(videoId: String) {
        val updated = _uiState.value.ytBookmarks.filterNot { it.videoId == videoId }
        YouTubeToolkitRepository.saveBookmarks(prefs, updated)
        _uiState.update {
            it.copy(
                ytBookmarks = updated,
                bannerMessage = "Bookmark removed"
            )
        }
    }

    fun selectYtBookmark(info: YouTubeVideoInfo) {
        _uiState.update {
            it.copy(
                ytUrlInput = info.originalUrl,
                ytActiveVideo = info,
                ytNotesText = "",
                ytExportedNotesPdf = null
            )
        }
    }

    fun generateYtAiNotes(outputLanguage: String) {
        val video = _uiState.value.ytActiveVideo ?: return
        if (_uiState.value.ytGeneratingNotes) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    ytGeneratingNotes = true,
                    ytNotesText = "",
                    ytExportedNotesPdf = null,
                    bannerMessage = null
                )
            }
            runCatching {
                geminiRepo.streamYouTubeStudyNotes(
                    videoTitle = video.title,
                    channelName = video.authorName,
                    videoUrl = video.originalUrl,
                    outputLanguage = outputLanguage,
                    onPartialText = { partial ->
                        _uiState.update { it.copy(ytNotesText = partial) }
                    }
                )
            }.onSuccess { full ->
                _uiState.update {
                    it.copy(
                        ytGeneratingNotes = false,
                        ytNotesText = full.ifBlank { it.ytNotesText },
                        bannerMessage = "AI Study Notes ready! Tap Export PDF to save."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        ytGeneratingNotes = false,
                        bannerMessage = err.message ?: "Could not generate AI notes right now."
                    )
                }
            }
        }
    }

    fun exportYtNotesToPdf(onPdfReady: (File, YouTubeVideoInfo) -> Unit) {
        val video = _uiState.value.ytActiveVideo ?: return
        val notes = _uiState.value.ytNotesText.trim()
        if (notes.isBlank() || _uiState.value.ytExportingPdf) return
        viewModelScope.launch {
            _uiState.update { it.copy(ytExportingPdf = true) }
            val res = YouTubeToolkitRepository.exportNotesToPdf(
                context = getApplication(),
                info = video,
                notesBody = notes
            )
            res.onSuccess { pdfFile ->
                _uiState.update {
                    it.copy(
                        ytExportingPdf = false,
                        ytExportedNotesPdf = pdfFile,
                        bannerMessage = "Notes saved as PDF: ${pdfFile.name}"
                    )
                }
                onPdfReady(pdfFile, video)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        ytExportingPdf = false,
                        bannerMessage = err.message ?: "Could not export notes PDF."
                    )
                }
            }
        }
    }

    // ─── WhatsApp Status & Vault ──────────────────────────────────────────────

    fun connectStatusFolder(treeUri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        prefs.edit().putString(keyStatusTreeUri, treeUri.toString()).apply()
        _uiState.update { it.copy(connectedFolderUri = treeUri) }
        scanStatusFolder(treeUri)
    }

    fun refreshConnectedStatusFolder() {
        val uri = _uiState.value.connectedFolderUri ?: return
        scanStatusFolder(uri)
    }

    private fun restoreConnectedStatusFolder() {
        val saved = prefs.getString(keyStatusTreeUri, null) ?: return
        val uri = runCatching { Uri.parse(saved) }.getOrNull() ?: return
        val persisted = getApplication<Application>().contentResolver.persistedUriPermissions
            .any { it.uri == uri && it.isReadPermission }
        if (persisted) {
            _uiState.update { it.copy(connectedFolderUri = uri) }
            scanStatusFolder(uri)
        }
    }

    private fun scanStatusFolder(treeUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningStatuses = true) }
            val items = SocialMediaRepository.scanSafStatusFolder(getApplication(), treeUri)
            _uiState.update {
                it.copy(
                    statusItems = items,
                    isScanningStatuses = false,
                    bannerMessage = if (items.isEmpty()) {
                        "No status photos/videos found in this folder. View a status in WhatsApp first, then refresh."
                    } else {
                        "Loaded ${items.size} status item(s)"
                    }
                )
            }
        }
    }

    fun saveStatusItem(item: StatusMediaItem) {
        viewModelScope.launch {
            val res = SocialMediaRepository.saveStatusUriToVaultAndGallery(
                context = getApplication(),
                uri = item.uri,
                suggestedName = item.displayName,
                mimeTypeHint = item.mimeType
            )
            res.onSuccess { saved ->
                refreshSavedMedia()
                _uiState.update {
                    it.copy(bannerMessage = "Status saved to Gallery & Vault: ${saved.displayName}")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(bannerMessage = err.message ?: "Could not save status.")
                }
            }
        }
    }

    fun importPickedMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            uris.forEach { uri ->
                val res = SocialMediaRepository.saveStatusUriToVaultAndGallery(
                    context = getApplication(),
                    uri = uri
                )
                if (res.isSuccess) count++
            }
            refreshSavedMedia()
            _uiState.update {
                it.copy(bannerMessage = "Saved $count media file(s) to your Media Vault & Gallery")
            }
        }
    }

    fun saveFileToGallery(item: SavedMediaItem) {
        viewModelScope.launch {
            val res = SocialMediaRepository.exportSavedFileToGallery(getApplication(), item)
            _uiState.update {
                it.copy(bannerMessage = res.getOrElse { err -> err.message ?: "Export failed" })
            }
        }
    }

    fun deleteSavedMedia(item: SavedMediaItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { item.file.delete() }
            refreshSavedMedia()
            _uiState.update { it.copy(bannerMessage = "Removed ${item.displayName}") }
        }
    }
}
