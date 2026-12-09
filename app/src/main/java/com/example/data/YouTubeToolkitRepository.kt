package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.model.SavedMediaItem
import com.example.model.YouTubeVideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Policy-compliant YouTube Toolkit:
 * - Official YouTube public oEmbed metadata inspection (title & channel)
 * - Public HD thumbnail downloader (maxresdefault / hqdefault JPG saved to Gallery)
 * - Watch-Later Bookmark manager
 * - Multi-page A4 Study Notes PDF exporter
 */
object YouTubeToolkitRepository {

    private const val PREF_BOOKMARKS_KEY = "yt_bookmarks_json_v1"

    private val videoIdRegexes = listOf(
        Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/shorts/|youtube\.com/embed/|youtube\.com/live/)([A-Za-z0-9_-]{11})""")
    )

    fun extractVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.length == 11 && trimmed.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
            return trimmed
        }
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val vParam = uri?.getQueryParameter("v")
        if (!vParam.isNullOrBlank() && vParam.length == 11) return vParam

        for (rx in videoIdRegexes) {
            val match = rx.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    suspend fun fetchVideoMetadata(rawUrl: String): Result<YouTubeVideoInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val videoId = extractVideoId(rawUrl)
                ?: throw IllegalArgumentException("Please paste a valid YouTube or Shorts link.")
            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val oembedUrl = URL("https://www.youtube.com/oembed?url=$encoded&format=json")

            var title = "YouTube Video ($videoId)"
            var author = "YouTube Creator"
            val conn = (oembedUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "PdfKrushnaTools/1.0 (Android)")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val jsonText = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                    val json = JSONObject(jsonText)
                    title = json.optString("title").takeIf { it.isNotBlank() } ?: title
                    author = json.optString("author_name").takeIf { it.isNotBlank() } ?: author
                }
            } finally {
                conn.disconnect()
            }

            YouTubeVideoInfo(
                videoId = videoId,
                originalUrl = canonicalUrl,
                title = title,
                authorName = author,
                hdThumbnailUrl = "https://img.youtube.com/vi/$videoId/maxresdefault.jpg",
                fallbackThumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
            )
        }
    }

    suspend fun saveHdThumbnailToGallery(
        context: Context,
        info: YouTubeVideoInfo
    ): Result<SavedMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val urlsToTry = listOf(info.hdThumbnailUrl, info.fallbackThumbnailUrl)
            var bytes: ByteArray? = null
            for (u in urlsToTry) {
                val attempt = runCatching {
                    val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 12_000
                        requestMethod = "GET"
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { it.readBytes() }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
                if (attempt != null && attempt.size > 2048) {
                    bytes = attempt
                    break
                }
            }
            val finalBytes = bytes ?: throw IllegalStateException("Could not fetch HD thumbnail for this video.")
            val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())
            val safeId = info.videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
            val destFile = File(SocialMediaRepository.mediaDir(context), "YT_Thumb_${safeId}_$stamp.jpg")
            FileOutputStream(destFile).use { it.write(finalBytes) }

            val item = SavedMediaItem(
                file = destFile,
                displayName = destFile.name,
                mimeType = "image/jpeg",
                sizeBytes = destFile.length(),
                modifiedAt = destFile.lastModified(),
                sourceLabel = "YouTube HD Thumbnail"
            )
            SocialMediaRepository.exportSavedFileToGallery(context, item)
            item
        }
    }

    suspend fun exportNotesToPdf(
        context: Context,
        info: YouTubeVideoInfo,
        notesBody: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val pageW = 595 // A4 @ 72dpi
            val pageH = 842
            val margin = 42f
            val contentW = pageW - margin * 2f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2A1B12")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6D4C41")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#3E2723")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F1B1D")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#D7CCC8")
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            var y = margin + 12f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageH - margin) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = margin + 12f
                }
            }

            fun drawWrapped(text: String, paint: Paint, lineHeight: Float) {
                val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    y += lineHeight * 0.6f
                    return
                }
                var line = StringBuilder()
                for (w in words) {
                    val candidate = if (line.isEmpty()) w else "$line $w"
                    if (paint.measureText(candidate) <= contentW) {
                        line = StringBuilder(candidate)
                    } else {
                        ensureSpace(lineHeight)
                        canvas.drawText(line.toString(), margin, y, paint)
                        y += lineHeight
                        line = StringBuilder(w)
                    }
                }
                if (line.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(line.toString(), margin, y, paint)
                    y += lineHeight
                }
            }

            // Header section
            drawWrapped(info.title, titlePaint, 23f)
            y += 4f
            drawWrapped("Channel: ${info.authorName}  •  ${info.originalUrl}", metaPaint, 15f)
            y += 6f
            canvas.drawLine(margin, y, pageW - margin, y, dividerPaint)
            y += 18f

            // Body lines
            notesBody.lines().forEach { rawLine ->
                val trimmed = rawLine.trim()
                when {
                    trimmed.isEmpty() -> y += 8f
                    trimmed.startsWith("#") -> {
                        y += 4f
                        drawWrapped(trimmed.trimStart('#').trim(), headingPaint, 18f)
                    }
                    else -> {
                        val cleaned = trimmed.replace("**", "")
                        drawWrapped(cleaned, bodyPaint, 16f)
                    }
                }
            }

            doc.finishPage(page)
            val outDir = File(context.filesDir, "krushna_outputs").apply { mkdirs() }
            val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(outDir, "YouTube_Notes_${info.videoId}_$stamp.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()
            outFile
        }
    }

    fun loadBookmarks(prefs: SharedPreferences): List<YouTubeVideoInfo> {
        val raw = prefs.getString(PREF_BOOKMARKS_KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("videoId")
                    if (id.isBlank()) continue
                    add(
                        YouTubeVideoInfo(
                            videoId = id,
                            originalUrl = o.optString("originalUrl", "https://www.youtube.com/watch?v=$id"),
                            title = o.optString("title", "YouTube Video"),
                            authorName = o.optString("authorName", "YouTube"),
                            hdThumbnailUrl = o.optString("hdThumbnailUrl", "https://img.youtube.com/vi/$id/maxresdefault.jpg"),
                            fallbackThumbnailUrl = o.optString("fallbackThumbnailUrl", "https://img.youtube.com/vi/$id/hqdefault.jpg"),
                            savedAtMillis = o.optLong("savedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(prefs: SharedPreferences, items: List<YouTubeVideoInfo>) {
        val arr = JSONArray()
        items.take(40).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("videoId", item.videoId)
                    put("originalUrl", item.originalUrl)
                    put("title", item.title)
                    put("authorName", item.authorName)
                    put("hdThumbnailUrl", item.hdThumbnailUrl)
                    put("fallbackThumbnailUrl", item.fallbackThumbnailUrl)
                    put("savedAtMillis", item.savedAtMillis)
                }
            )
        }
        prefs.edit().putString(PREF_BOOKMARKS_KEY, arr.toString()).apply()
    }
}
