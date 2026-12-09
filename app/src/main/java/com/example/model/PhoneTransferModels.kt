package com.example.model

import android.net.Uri
import java.io.File

enum class TransferTab(val labelEn: String, val labelMr: String) {
    SEND("Send", "पाठवा (Send)"),
    RECEIVE("Receive", "मिळवा (Receive)"),
    HISTORY("Received", "आलेल्या फाईल्स")
}

data class OutgoingTransferItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String
)

data class DiscoveredPeerPhone(
    val serviceName: String,
    val displayLabel: String,
    val host: String,
    val port: Int,
    val isSenderMode: Boolean
)

data class RemotePeerFile(
    val index: Int,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String
)

data class RemotePeerManifest(
    val deviceName: String,
    val host: String,
    val port: Int,
    val files: List<RemotePeerFile>
)

data class ReceivedTransferFile(
    val file: File,
    val mimeType: String,
    val receivedAtMillis: Long,
    val savedToDownloads: Boolean = false
)

data class TransferProgressState(
    val isActive: Boolean = false,
    val currentFileName: String = "",
    val completedFiles: Int = 0,
    val totalFiles: Int = 0,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val speedMbps: Float = 0f
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}
