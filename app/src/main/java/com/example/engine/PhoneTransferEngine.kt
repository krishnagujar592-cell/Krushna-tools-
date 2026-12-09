package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.OutgoingTransferItem
import com.example.model.ReceivedTransferFile
import com.example.model.RemotePeerFile
import com.example.model.RemotePeerManifest
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real High-Speed Local Wi-Fi / Hotspot Phone-to-Phone File Transfer Engine.
 *
 * - Runs a lightweight local HTTP/TCP streaming server on the device's Wi-Fi / Hotspot LAN IP
 *   so BOTH phones can transfer files at full Wi-Fi speed (no internet data required).
 * - Supports App-to-App direct pull (`GET /api/manifest`, `GET /api/file/{i}`) AND push (`POST /api/upload`),
 *   PLUS a built-in responsive web portal (`GET /`) so even an iPhone or another phone without the app
 *   can download & upload files from its browser!
 * - Zero storage permissions required: uses SAF Uri streams for sending and app-private + MediaStore.Downloads for receiving.
 */
object PhoneTransferEngine {

    const val DEFAULT_PORT = 8787
    private const val STREAM_BUFFER_SIZE = 64 * 1024

    fun inspectOutgoingUri(context: Context, uri: Uri): OutgoingTransferItem? {
        return runCatching {
            var name = "file_${System.currentTimeMillis()}"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nIdx >= 0) name = c.getString(nIdx) ?: name
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (sIdx >= 0) size = c.getLong(sIdx)
                }
            }
            val mime = context.contentResolver.getType(uri) ?: guessMimeFromName(name)
            OutgoingTransferItem(
                id = UUID.randomUUID().toString(),
                uri = uri,
                displayName = sanitizeFileName(name),
                sizeBytes = size.coerceAtLeast(0L),
                mimeType = mime
            )
        }.getOrNull()
    }

    /**
     * Finds the device's active local Wi-Fi or Hotspot IPv4 address (e.g., 192.168.1.42 or 192.168.43.1).
     */
    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            var fallback: String? = null
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                val ifName = ni.name.lowercase()
                for (addr in ni.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ifName.startsWith("wlan") || ifName.startsWith("ap") || ifName.startsWith("swlan")) {
                            return@runCatching ip
                        }
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            fallback = ip
                        }
                    }
                }
            }
            fallback
        }.getOrNull()
    }

    fun getReceivedDirectory(context: Context): File =
        File(context.filesDir, "phone_transfers/received").apply { mkdirs() }

    fun listReceivedFiles(context: Context): List<ReceivedTransferFile> {
        val dir = getReceivedDirectory(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                ReceivedTransferFile(
                    file = f,
                    mimeType = guessMimeFromName(f.name),
                    receivedAtMillis = f.lastModified(),
                    savedToDownloads = false
                )
            }
            .orEmpty()
    }

    fun saveFileToPublicDownloads(context: Context, file: File, mimeType: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PDFKrushnaShare")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out, STREAM_BUFFER_SIZE) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Client: Fetch manifest from another phone running Krushna Drop.
     */
    fun fetchPeerManifest(host: String, port: Int): RemotePeerManifest {
        val url = URL("http://$host:$port/api/manifest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 8000
        }
        try {
            val code = conn.responseCode
            if (code != 200) throw IllegalStateException("Peer returned HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val json = JSONObject(body)
            val device = json.optString("device", "Nearby Phone")
            val arr = json.optJSONArray("files") ?: JSONArray()
            val files = ArrayList<RemotePeerFile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                files.add(
                    RemotePeerFile(
                        index = obj.optInt("index", i),
                        name = sanitizeFileName(obj.optString("name", "file_$i")),
                        sizeBytes = obj.optLong("size", 0L),
                        mimeType = obj.optString("mime", "application/octet-stream")
                    )
                )
            }
            return RemotePeerManifest(deviceName = device, host = host, port = port, files = files)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Client: Download a remote file from a peer phone at full Wi-Fi speed.
     */
    fun downloadFileFromPeer(
        context: Context,
        host: String,
        port: Int,
        remoteFile: RemotePeerFile,
        onBytesProgress: (Long) -> Unit
    ): File {
        val url = URL("http://$host:$port/api/file/${remoteFile.index}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 30000
        }
        val outFile = uniqueTargetFile(getReceivedDirectory(context), remoteFile.name)
        try {
            if (conn.responseCode != 200) {
                throw IllegalStateException("Download failed (HTTP ${conn.responseCode})")
            }
            BufferedInputStream(conn.inputStream, STREAM_BUFFER_SIZE).use { input ->
                BufferedOutputStream(FileOutputStream(outFile), STREAM_BUFFER_SIZE).use { output ->
                    val buf = ByteArray(STREAM_BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        copied += read
                        onBytesProgress(copied)
                    }
                    output.flush()
                }
            }
            return outFile
        } catch (e: Exception) {
            outFile.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Client: Push an outgoing file directly to a Receiver Phone (`POST /api/upload`).
     */
    fun pushFileToPeer(
        context: Context,
        host: String,
        port: Int,
        item: OutgoingTransferItem,
        onBytesProgress: (Long) -> Unit
    ) {
        val encodedName = URLEncoder.encode(item.displayName, "UTF-8")
        val encodedMime = URLEncoder.encode(item.mimeType, "UTF-8")
        val url = URL("http://$host:$port/api/upload?name=$encodedName&mime=$encodedMime")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 6000
            readTimeout = 30000
            setRequestProperty("Content-Type", "application/octet-stream")
            if (item.sizeBytes > 0L) {
                setFixedLengthStreamingMode(item.sizeBytes)
            } else {
                setChunkedStreamingMode(STREAM_BUFFER_SIZE)
            }
        }
        try {
            val stream = context.contentResolver.openInputStream(item.uri)
                ?: throw IllegalStateException("Cannot read ${item.displayName}")
            stream.use { input ->
                BufferedOutputStream(conn.outputStream, STREAM_BUFFER_SIZE).use { output ->
                    val buf = ByteArray(STREAM_BUFFER_SIZE)
                    var sent = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        sent += read
                        onBytesProgress(sent)
                    }
                    output.flush()
                }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Receiver declined upload (HTTP $code)")
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Embedded High-Speed HTTP Server for Phone-to-Phone Sending & Receiving.
     */
    class LocalTransferServer(
        private val context: Context,
        private val deviceName: String,
        private val outgoingProvider: () -> List<OutgoingTransferItem>,
        private val onFileReceived: (File, String) -> Unit,
        private val onFileServed: (String) -> Unit
    ) {
        private var serverSocket: ServerSocket? = null
        private val running = AtomicBoolean(false)
        private val executor = Executors.newCachedThreadPool()

        val actualPort: Int
            get() = serverSocket?.localPort ?: DEFAULT_PORT

        fun start(preferredPort: Int = DEFAULT_PORT): Int {
            if (running.get()) return actualPort
            val ss = runCatching { ServerSocket(preferredPort) }
                .getOrElse { ServerSocket(0) }
            serverSocket = ss
            running.set(true)
            executor.execute {
                while (running.get()) {
                    val client = try {
                        ss.accept()
                    } catch (_: Exception) {
                        break
                    }
                    executor.execute { handleClient(client) }
                }
            }
            return ss.localPort
        }

        fun stop() {
            running.set(false)
            runCatching { serverSocket?.close() }
            serverSocket = null
        }

        private fun handleClient(socket: Socket) {
            socket.use { sock ->
                runCatching {
                    sock.soTimeout = 30_000
                    val input = BufferedInputStream(sock.getInputStream(), STREAM_BUFFER_SIZE)
                    val output = BufferedOutputStream(sock.getOutputStream(), STREAM_BUFFER_SIZE)

                    val requestLine = readHttpLine(input) ?: return
                    val parts = requestLine.split(" ")
                    if (parts.size < 2) return
                    val method = parts[0].uppercase()
                    val fullTarget = parts[1]

                    val headers = HashMap<String, String>()
                    while (true) {
                        val line = readHttpLine(input) ?: break
                        if (line.isEmpty()) break
                        val colon = line.indexOf(':')
                        if (colon > 0) {
                            headers[line.substring(0, colon).trim().lowercase()] =
                                line.substring(colon + 1).trim()
                        }
                    }

                    val pathOnly = fullTarget.substringBefore('?')
                    val queryStr = fullTarget.substringAfter('?', "")

                    when {
                        method == "GET" && (pathOnly == "/" || pathOnly == "/index.html") -> {
                            serveWebPortalHtml(output)
                        }
                        method == "GET" && pathOnly == "/api/manifest" -> {
                            serveManifestJson(output)
                        }
                        method == "GET" && pathOnly.startsWith("/api/file/") -> {
                            val idx = pathOnly.removePrefix("/api/file/").toIntOrNull()
                            serveFileByIndex(output, idx)
                        }
                        method == "POST" && pathOnly == "/api/upload" -> {
                            handleRawUpload(input, output, headers, queryStr)
                        }
                        else -> {
                            writeSimpleResponse(output, 404, "Not Found", "text/plain", "Not Found".toByteArray())
                        }
                    }
                }
            }
        }

        private fun serveManifestJson(output: OutputStream) {
            val items = outgoingProvider()
            val arr = JSONArray()
            items.forEachIndexed { idx, item ->
                arr.put(
                    JSONObject().apply {
                        put("index", idx)
                        put("name", item.displayName)
                        put("size", item.sizeBytes)
                        put("mime", item.mimeType)
                    }
                )
            }
            val root = JSONObject().apply {
                put("device", deviceName)
                put("files", arr)
            }
            val bytes = root.toString().toByteArray(Charsets.UTF_8)
            writeSimpleResponse(output, 200, "OK", "application/json; charset=utf-8", bytes)
        }

        private fun serveFileByIndex(output: OutputStream, index: Int?) {
            val items = outgoingProvider()
            val item = if (index != null && index in items.indices) items[index] else null
            if (item == null) {
                writeSimpleResponse(output, 404, "Not Found", "text/plain", "File not found".toByteArray())
                return
            }
            val safeName = sanitizeFileName(item.displayName)
            val stream = context.contentResolver.openInputStream(item.uri)
            if (stream == null) {
                writeSimpleResponse(output, 500, "Server Error", "text/plain", "Unable to read file".toByteArray())
                return
            }
            stream.use { input ->
                val headerSb = StringBuilder()
                    .append("HTTP/1.1 200 OK\r\n")
                    .append("Content-Type: ${item.mimeType}\r\n")
                    .append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
                if (item.sizeBytes > 0L) {
                    headerSb.append("Content-Length: ${item.sizeBytes}\r\n")
                }
                headerSb.append("Connection: close\r\n\r\n")
                output.write(headerSb.toString().toByteArray(Charsets.UTF_8))

                val buf = ByteArray(STREAM_BUFFER_SIZE)
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    output.write(buf, 0, r)
                }
                output.flush()
            }
            onFileServed(safeName)
        }

        private fun handleRawUpload(
            input: InputStream,
            output: OutputStream,
            headers: Map<String, String>,
            queryStr: String
        ) {
            val queryParams = parseQuery(queryStr)
            val rawName = queryParams["name"] ?: "Received_${System.currentTimeMillis()}.bin"
            val safeName = sanitizeFileName(rawName)
            val mime = queryParams["mime"] ?: guessMimeFromName(safeName)
            val contentLength = headers["content-length"]?.toLongOrNull() ?: -1L
            if (contentLength <= 0L) {
                writeSimpleResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Empty upload"}""".toByteArray())
                return
            }

            val outFile = uniqueTargetFile(getReceivedDirectory(context), safeName)
            try {
                BufferedOutputStream(FileOutputStream(outFile), STREAM_BUFFER_SIZE).use { fos ->
                    val buf = ByteArray(STREAM_BUFFER_SIZE)
                    var remaining = contentLength
                    while (remaining > 0L) {
                        val toRead = minOf(buf.size.toLong(), remaining).toInt()
                        val read = input.read(buf, 0, toRead)
                        if (read <= 0) break
                        fos.write(buf, 0, read)
                        remaining -= read
                    }
                    fos.flush()
                }
                onFileReceived(outFile, mime)
                val resp = JSONObject().apply {
                    put("ok", true)
                    put("file", outFile.name)
                    put("size", outFile.length())
                }.toString().toByteArray(Charsets.UTF_8)
                writeSimpleResponse(output, 200, "OK", "application/json; charset=utf-8", resp)
            } catch (e: Exception) {
                outFile.delete()
                writeSimpleResponse(output, 500, "Server Error", "text/plain", (e.message ?: "Upload error").toByteArray())
            }
        }

        private fun serveWebPortalHtml(output: OutputStream) {
            val items = outgoingProvider()
            val listHtml = if (items.isEmpty()) {
                "<p class='muted'>No files queued on this phone right now. You can upload a file below to send it to this phone!</p>"
            } else {
                items.mapIndexed { idx, item ->
                    val escName = escapeHtml(item.displayName)
                    val sizeStr = formatFileSize(item.sizeBytes)
                    """
                    <div class='row'>
                      <div class='info'>
                        <div class='name'>$escName</div>
                        <div class='meta'>$sizeStr</div>
                      </div>
                      <a class='btn' href='/api/file/$idx'>Download</a>
                    </div>
                    """.trimIndent()
                }.joinToString("\n")
            }

            val html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="utf-8" />
                  <meta name="viewport" content="width=device-width,initial-scale=1" />
                  <title>PDF Krushna Drop — ${escapeHtml(deviceName)}</title>
                  <style>
                    body{margin:0;font-family:-apple-system,BlinkMacSystemFont,sans-serif;background:#161315;color:#F7F3EF;padding:18px;}
                    .card{max-width:520px;margin:0 auto 16px;background:#241F22;border:1px solid #3D3330;border-radius:20px;padding:18px;}
                    h1{margin:0 0 6px;font-size:20px;color:#E6B98E;}
                    .muted{color:#B8ACA4;font-size:13px;margin:0 0 12px;}
                    .row{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:10px 0;border-bottom:1px solid #332B29;}
                    .row:last-child{border-bottom:none;}
                    .name{font-weight:600;font-size:14px;word-break:break-all;}
                    .meta{font-size:12px;color:#B8ACA4;}
                    .btn{background:#C88A56;color:#1A130F;text-decoration:none;font-weight:700;padding:8px 14px;border-radius:12px;font-size:13px;border:none;cursor:pointer;}
                    input[type=file]{width:100%;margin:10px 0;color:#F7F3EF;}
                    #status{margin-top:8px;font-size:13px;color:#86EFAC;}
                  </style>
                </head>
                <body>
                  <div class="card">
                    <h1>PDF Krushna Drop</h1>
                    <p class="muted">Connected to ${escapeHtml(deviceName)} over fast Wi-Fi</p>
                    $listHtml
                  </div>
                  <div class="card">
                    <h1>Send File to ${escapeHtml(deviceName)}</h1>
                    <p class="muted">Pick any photo, video, audio or PDF from this phone:</p>
                    <input id="f" type="file" multiple />
                    <button class="btn" onclick="sendFiles()">Upload to Phone</button>
                    <div id="status"></div>
                  </div>
                  <script>
                    async function sendFiles(){
                      const files = document.getElementById('f').files;
                      const st = document.getElementById('status');
                      if(!files.length){ st.textContent='Please choose at least one file.'; return; }
                      for(let i=0;i<files.length;i++){
                        const file = files[i];
                        st.textContent = 'Sending ' + file.name + ' (' + (i+1) + '/' + files.length + ')...';
                        const url = '/api/upload?name=' + encodeURIComponent(file.name) + '&mime=' + encodeURIComponent(file.type || 'application/octet-stream');
                        const res = await fetch(url, { method:'POST', body: file });
                        if(!res.ok){ st.textContent='Failed: ' + file.name; return; }
                      }
                      st.textContent = 'All ' + files.length + ' file(s) sent successfully!';
                    }
                  </script>
                </body>
                </html>
            """.trimIndent()
            writeSimpleResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
        }

        private fun writeSimpleResponse(
            output: OutputStream,
            code: Int,
            reason: String,
            contentType: String,
            body: ByteArray
        ) {
            val headers = "HTTP/1.1 $code $reason\r\n" +
                "Content-Type: $contentType\r\n" +
                "Content-Length: ${body.size}\r\n" +
                "Connection: close\r\n\r\n"
            output.write(headers.toByteArray(Charsets.UTF_8))
            output.write(body)
            output.flush()
        }

        private fun readHttpLine(input: InputStream): String? {
            val sb = StringBuilder()
            var prev = -1
            while (true) {
                val ch = input.read()
                if (ch == -1) {
                    return if (sb.isEmpty()) null else sb.toString()
                }
                if (ch == '\n'.code) {
                    if (prev == '\r'.code && sb.isNotEmpty()) {
                        sb.deleteCharAt(sb.length - 1)
                    }
                    return sb.toString()
                }
                sb.append(ch.toChar())
                prev = ch
                if (sb.length > 4096) return sb.toString()
            }
        }
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = HashMap<String, String>()
        query.split('&').forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault(pair.substring(0, idx))
                val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault(pair.substring(idx + 1))
                map[k] = v
            }
        }
        return map
    }

    fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\r\\n\\t\"<>|:*?]"), "_")
            .trim()
        return if (base.isBlank() || base == "." || base == "..") {
            "Transfer_${System.currentTimeMillis()}.bin"
        } else {
            base.take(120)
        }
    }

    private fun uniqueTargetFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${stem}_$counter$ext")
            counter++
        }
        return candidate
    }

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    fun guessMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4", "mov", "mkv" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "wav" -> "audio/wav"
            "txt" -> "text/plain"
            "zip" -> "application/zip"
            "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return "%.2f MB".format(mb)
        return "%.2f GB".format(mb / 1024.0)
    }
}
