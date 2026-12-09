package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.model.SavedMediaItem
import com.example.model.StatusMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface DirectDownloadResult {
    data class Success(val item: SavedMediaItem) : DirectDownloadResult
    data class ProtectedPlatformNotice(
        val platformName: String,
        val originalUrl: String
    ) : DirectDownloadResult
    data class Error(val message: String) : DirectDownloadResult
}

/**
 * Play-policy-compliant Media & Status Repository:
 * - Zero broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` / `MANAGE_EXTERNAL_STORAGE`).
 * - Uses Android Storage Access Framework (`OpenDocumentTree`) + Android Photo Picker (`PickVisualMedia`).
 * - Downloads genuine direct media URLs (MP4, WebM, MOV, MP3, JPG, PNG, PDF) via `HttpURLConnection`
 *   with live progress and saves into the app's private media vault and user-approved `MediaStore` Downloads.
 */
object SocialMediaRepository {

    private const val MAX_DIRECT_DOWNLOAD_BYTES = 120L * 1024L * 1024L // 120 MB safety cap

    private val protectedSocialHosts = mapOf(
        "youtube.com" to "YouTube",
        "youtu.be" to "YouTube",
        "instagram.com" to "Instagram",
        "facebook.com" to "Facebook",
        "fb.watch" to "Facebook",
        "tiktok.com" to "TikTok",
        "snapchat.com" to "Snapchat",
        "x.com" to "X (Twitter)",
        "twitter.com" to "X (Twitter)"
    )

    fun mediaDir(context: Context): File =
        File(context.filesDir, "krushna_media").apply { if (!exists()) mkdirs() }

    fun listSavedMedia(context: Context): List<SavedMediaItem> {
        val dir = mediaDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0 }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val ext = file.extension.lowercase(Locale.US)
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    ?: guessMimeFromExt(ext)
                val src = when {
                    file.name.startsWith("Status_", ignoreCase = true) -> "Status Saver"
                    else -> "Media Download"
                }
                SavedMediaItem(
                    file = file,
                    displayName = file.name,
                    mimeType = mime,
                    sizeBytes = file.length(),
                    modifiedAt = file.lastModified(),
                    sourceLabel = src
                )
            }
            ?: emptyList()
    }

    /**
     * Downloads a direct media URL (e.g., `.mp4`, `.webm`, `.jpg`, `.png`, `.mp3`, `.pdf`).
     * Detects protected third-party webpage URLs (YouTube/Instagram/Facebook/etc.) transparently
     * instead of scraping DRM/copyrighted streams or mocking downloads.
     */
    suspend fun downloadDirectMediaUrl(
        context: Context,
        rawUrl: String,
        onProgress: (Float) -> Unit
    ): DirectDownloadResult = withContext(Dispatchers.IO) {
        val cleaned = rawUrl.trim()
        if (!cleaned.startsWith("https://", ignoreCase = true) &&
            !cleaned.startsWith("http://", ignoreCase = true)
        ) {
            return@withContext DirectDownloadResult.Error(
                "Please enter a valid https:// media link."
            )
        }

        val parsedUrl = runCatching { URL(cleaned) }.getOrElse {
            return@withContext DirectDownloadResult.Error("Invalid URL format.")
        }
        val host = parsedUrl.host.lowercase(Locale.US).removePrefix("www.").removePrefix("m.")

        // Check if URL is a webpage on a protected social platform (not a direct media stream)
        val matchedPlatform = protectedSocialHosts.entries.firstOrNull { (domain, _) ->
            host == domain || host.endsWith(".$domain")
        }?.value
        val pathLower = parsedUrl.path.lowercase(Locale.US)
        val looksLikeDirectFile = listOf(".mp4", ".webm", ".mov", ".m4v", ".mp3", ".m4a", ".jpg", ".jpeg", ".png", ".webp", ".pdf")
            .any { pathLower.endsWith(it) }

        if (matchedPlatform != null && !looksLikeDirectFile) {
            return@withContext DirectDownloadResult.ProtectedPlatformNotice(
                platformName = matchedPlatform,
                originalUrl = cleaned
            )
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "PdfKrushnaTools/1.0 (Android)")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext DirectDownloadResult.Error("Server returned HTTP $code.")
            }

            val contentType = conn.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
            if (contentType.startsWith("text/html")) {
                return@withContext DirectDownloadResult.ProtectedPlatformNotice(
                    platformName = host.substringBefore('.').replaceFirstChar { it.uppercase() },
                    originalUrl = cleaned
                )
            }

            val totalBytes = conn.contentLengthLong
            if (totalBytes > MAX_DIRECT_DOWNLOAD_BYTES) {
                return@withContext DirectDownloadResult.Error("File exceeds 120 MB direct download limit.")
            }

            val ext = resolveExtension(contentType, pathLower)
            val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())
            val rawBase = pathLower.substringAfterLast('/').substringBefore('.').replace(Regex("[^A-Za-z0-9_-]"), "_").take(22)
            val safeName = "${rawBase.ifBlank { "Media" }}_$stamp.$ext"
            val destFile = File(mediaDir(context), safeName)

            conn.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read = input.read(buf)
                    while (read != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (downloaded > MAX_DIRECT_DOWNLOAD_BYTES) {
                            destFile.delete()
                            return@withContext DirectDownloadResult.Error("Download exceeded 120 MB limit.")
                        }
                        if (totalBytes > 0) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                        read = input.read(buf)
                    }
                }
            }

            onProgress(1f)
            val finalMime = contentType.ifBlank { guessMimeFromExt(ext) }
            DirectDownloadResult.Success(
                SavedMediaItem(
                    file = destFile,
                    displayName = destFile.name,
                    mimeType = finalMime,
                    sizeBytes = destFile.length(),
                    modifiedAt = destFile.lastModified(),
                    sourceLabel = "Direct Download"
                )
            )
        } catch (e: Exception) {
            DirectDownloadResult.Error(e.message ?: "Download failed. Check your internet connection.")
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Reads photos and videos from a user-approved Storage Access Framework (SAF) folder tree
     * (e.g., `Android/media/com.whatsapp/WhatsApp/Media/.Statuses` or any chosen folder).
     */
    suspend fun scanSafStatusFolder(
        context: Context,
        treeUri: Uri
    ): List<StatusMediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<StatusMediaItem>()
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return@withContext emptyList()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "status"
                    if (name.startsWith(".nomedia", ignoreCase = true)) continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    val isMedia = mime.startsWith("image/") || mime.startsWith("video/")
                    if (!isMedia) continue

                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) else System.currentTimeMillis()
                    val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                    result.add(
                        StatusMediaItem(
                            id = childId,
                            uri = itemUri,
                            displayName = name,
                            mimeType = mime,
                            sizeBytes = size,
                            modifiedAt = modified
                        )
                    )
                }
            }
        }

        result.sortedByDescending { it.modifiedAt }
    }

    /**
     * Copies a status photo/video URI (from SAF or Photo Picker) into the app's persistent
     * Saved Media Vault AND optionally exports to device Gallery/Downloads via MediaStore (Android 10+).
     */
    suspend fun saveStatusUriToVaultAndGallery(
        context: Context,
        uri: Uri,
        suggestedName: String? = null,
        mimeTypeHint: String? = null
    ): Result<SavedMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val resolvedMime = mimeTypeHint?.takeIf { it.isNotBlank() }
                ?: cr.getType(uri)
                ?: "image/jpeg"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolvedMime)
                ?: if (resolvedMime.startsWith("video/")) "mp4" else "jpg"
            val baseName = (suggestedName ?: queryDisplayName(context, uri))
                .substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .take(24)
                .ifBlank { "Status" }
            val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())
            val finalName = "Status_${baseName}_$stamp.$ext"
            val destFile = File(mediaDir(context), finalName)

            cr.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read selected media.")

            // Also save into public Gallery / Downloads via scoped MediaStore (zero permissions needed on Android 10+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { exportFileToPublicMediaStore(context, destFile, resolvedMime) }
            }

            SavedMediaItem(
                file = destFile,
                displayName = destFile.name,
                mimeType = resolvedMime,
                sizeBytes = destFile.length(),
                modifiedAt = destFile.lastModified(),
                sourceLabel = "Status Saver"
            )
        }
    }

    suspend fun exportSavedFileToGallery(
        context: Context,
        item: SavedMediaItem
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                exportFileToPublicMediaStore(context, item.file, item.mimeType)
                "Saved to Gallery / Downloads: ${item.displayName}"
            } else {
                "Use Save button to choose destination folder."
            }
        }
    }

    private fun exportFileToPublicMediaStore(context: Context, file: File, mimeType: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val cr = context.contentResolver
        val (collection, relativePath) = when {
            mimeType.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/PDFKrushna"
            mimeType.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/PDFKrushna"
            else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/PDFKrushna"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val inserted = cr.insert(collection, values) ?: return
        cr.openOutputStream(inserted)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        cr.update(inserted, values, null, null)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx) ?: "media"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "media"
    }

    private fun resolveExtension(contentType: String, pathLower: String): String {
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(contentType)
        if (!fromMime.isNullOrBlank()) return fromMime
        val fromPath = pathLower.substringAfterLast('.', "")
        if (fromPath.length in 2..5 && fromPath.all { it.isLetterOrDigit() }) return fromPath
        return when {
            contentType.startsWith("video/") -> "mp4"
            contentType.startsWith("image/") -> "jpg"
            contentType.startsWith("audio/") -> "mp3"
            contentType == "application/pdf" -> "pdf"
            else -> "mp4"
        }
    }

    private fun guessMimeFromExt(ext: String): String = when (ext) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "mp3" -> "audio/mpeg"
        "pdf" -> "application/pdf"
        else -> "application/octet-stream"
    }
}
