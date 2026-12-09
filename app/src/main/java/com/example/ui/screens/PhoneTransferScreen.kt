package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.engine.PhoneTransferEngine
import com.example.model.AppLanguage
import com.example.model.DiscoveredPeerPhone
import com.example.model.ReceivedTransferFile
import com.example.model.TransferTab
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.PhoneTransferUiState
import java.io.File

@Composable
fun PhoneTransferScreen(
    uiState: PhoneTransferUiState,
    onBack: () -> Unit,
    onSelectTab: (TransferTab) -> Unit,
    onRefreshNetwork: () -> Unit,
    onAddOutgoingUris: (List<Uri>) -> Unit,
    onRemoveOutgoingItem: (String) -> Unit,
    onClearOutgoing: () -> Unit,
    onStartServer: (Boolean) -> Unit,
    onStopServer: () -> Unit,
    onStartRadar: () -> Unit,
    onStopRadar: () -> Unit,
    onUpdateManualAddress: (String) -> Unit,
    onConnectManualAddress: (String) -> Unit,
    onConnectPeer: (DiscoveredPeerPhone) -> Unit,
    onPushToPeer: (DiscoveredPeerPhone) -> Unit,
    onDisconnectPeer: () -> Unit,
    onDownloadAllFromPeer: () -> Unit,
    onSaveReceivedToDownloads: (ReceivedTransferFile) -> Unit,
    onDeleteReceivedFile: (File) -> Unit,
    onPreviewPdf: (File) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMr = LocalAppLanguage.current == AppLanguage.MARATHI
    val glass = LocalGlassTokens.current
    val scroll = rememberScrollState()

    // Zero-permission multi-file picker for ANY file type (PDF, Photo, Video, Audio, APK, ZIP)
    val multiFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onAddOutgoingUris(uris)
    }

    // Automatically scan for nearby phones while this screen is visible
    LaunchedEffect(Unit) {
        onRefreshNetwork()
        onStartRadar()
    }
    DisposableEffect(Unit) {
        onDispose { onStopRadar() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Top Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("transfer_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMr) "फोन-टू-फोन फाईल ट्रान्सफर" else "Phone-to-Phone Transfer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uiState.localIp?.let { "Wi-Fi Ready • $it" }
                        ?: if (isMr) "दोन्ही फोन एकाच Wi-Fi किंवा हॉटस्पॉटवर जोडा" else "Connect both phones to same Wi-Fi or Hotspot",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    onRefreshNetwork()
                    onStartRadar()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh Wi-Fi")
            }
        }

        // 2. 3-Way iOS Segmented Pill: Send | Receive | Received
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = glass.glassFillBottom,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransferTab.entries.forEach { tab ->
                    val selected = uiState.activeTab == tab
                    val label = if (isMr) tab.labelMr else tab.labelEn
                    val countSuffix = when (tab) {
                        TransferTab.SEND -> if (uiState.outgoingFiles.isNotEmpty()) " (${uiState.outgoingFiles.size})" else ""
                        TransferTab.HISTORY -> if (uiState.receivedFiles.isNotEmpty()) " (${uiState.receivedFiles.size})" else ""
                        TransferTab.RECEIVE -> ""
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .then(if (selected) Modifier.background(glass.primaryGradient) else Modifier)
                            .clickable { onSelectTab(tab) }
                            .testTag("transfer_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$label$countSuffix",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) glass.fabContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Live Transfer Speed & Progress Bar
        AnimatedVisibility(visible = uiState.progress.isActive) {
            LuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                cornerRadius = 18.dp,
                accentTint = Color(0xFF0EA5E9)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.progress.currentFileName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "%.1f MB/s".format(uiState.progress.speedMbps),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF0EA5E9),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { uiState.progress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "${uiState.progress.completedFiles}/${uiState.progress.totalFiles} • ${PhoneTransferEngine.formatFileSize(uiState.progress.bytesTransferred)} / ${PhoneTransferEngine.formatFileSize(uiState.progress.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Status Banner
        val banner = uiState.statusMessage
        AnimatedVisibility(visible = !banner.isNullOrBlank()) {
            if (!banner.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearStatus, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 5. Tab Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.activeTab) {
                TransferTab.SEND -> {
                    SendTabContent(
                        uiState = uiState,
                        isMr = isMr,
                        onPickFiles = { multiFilePicker.launch(arrayOf("*/*")) },
                        onRemoveItem = onRemoveOutgoingItem,
                        onClearAll = onClearOutgoing,
                        onStartSendServer = { onStartServer(true) },
                        onStopServer = onStopServer,
                        onPushToPeer = onPushToPeer,
                        onCopyUrl = { url -> copyToClipboard(context, url) },
                        onShareUrl = { url -> shareTextLink(context, url) },
                        onSystemQuickShare = { shareUrisWithSystem(context, uiState.outgoingFiles.map { it.uri }) }
                    )
                }
                TransferTab.RECEIVE -> {
                    ReceiveTabContent(
                        uiState = uiState,
                        isMr = isMr,
                        onStartReceiveServer = { onStartServer(false) },
                        onStopServer = onStopServer,
                        onUpdateManualAddress = onUpdateManualAddress,
                        onConnectManual = { onConnectManualAddress(uiState.manualPeerAddress) },
                        onConnectPeer = onConnectPeer,
                        onDisconnectPeer = onDisconnectPeer,
                        onDownloadAll = onDownloadAllFromPeer,
                        onCopyUrl = { url -> copyToClipboard(context, url) }
                    )
                }
                TransferTab.HISTORY -> {
                    ReceivedHistoryContent(
                        files = uiState.receivedFiles,
                        isMr = isMr,
                        onOpenFile = { item ->
                            if (item.mimeType == "application/pdf") {
                                onPreviewPdf(item.file)
                            } else {
                                openReceivedFile(context, item.file, item.mimeType)
                            }
                        },
                        onSaveDownloads = onSaveReceivedToDownloads,
                        onShareFile = { item -> shareReceivedFile(context, item.file, item.mimeType) },
                        onDeleteFile = { onDeleteReceivedFile(it.file) }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SendTabContent(
    uiState: PhoneTransferUiState,
    isMr: Boolean,
    onPickFiles: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearAll: () -> Unit,
    onStartSendServer: () -> Unit,
    onStopServer: () -> Unit,
    onPushToPeer: (DiscoveredPeerPhone) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onSystemQuickShare: () -> Unit
) {
    // Step 1: Select Any Files
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTint = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isMr) "१. पाठवायच्या फाईल्स निवडा" else "1. Select Any Files to Send",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.outgoingFiles.isNotEmpty()) {
                    Text(
                        text = if (isMr) "सर्व काढा" else "Clear",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.clickable(onClick = onClearAll)
                    )
                }
            }
            Text(
                text = if (isMr) {
                    "PDF, फोटो, व्हिडिओ, ऑडिओ, ZIP किंवा कोणतीही फाईल — इंटरनेट डेटा न वापरता सुपर-फास्ट Wi-Fi ट्रान्सफर!"
                } else {
                    "Send PDFs, photos, videos, audio, ZIPs or any document at full Wi-Fi speed with zero mobile data."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onPickFiles,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_pick_files_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isMr) "फाईल / फोटो / व्हिडिओ निवडा" else "Choose Files (PDF, Photo, Video, Audio)",
                    fontWeight = FontWeight.Bold
                )
            }

            if (uiState.outgoingFiles.isNotEmpty()) {
                val totalSize = uiState.outgoingFiles.sumOf { it.sizeBytes }
                Text(
                    text = "${uiState.outgoingFiles.size} file(s) • ${PhoneTransferEngine.formatFileSize(totalSize)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                uiState.outgoingFiles.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(PhoneTransferEngine.formatFileSize(item.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemoveItem(item.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    // Step 2: Start High-Speed Wi-Fi Drop Server (Works with 2nd Phone App OR Browser!)
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTint = if (uiState.serverRunning) Color(0xFF10B981) else Color(0xFF0EA5E9)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isMr) "२. दुसऱ्या फोनवर पाठवा (Wi-Fi / Hotspot)" else "2. Send to 2nd Phone (Wi-Fi / Hotspot)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (uiState.serverRunning && uiState.connectionUrl != null) {
                val url = uiState.connectionUrl!!
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isMr) "ट्रान्सफर चालू आहे! दुसऱ्या फोनवर उघडा:" else "LIVE! Open on 2nd Phone (App or Chrome/Safari):",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF10B981),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = url,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyUrl(url) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "कॉपी लिंक" else "Copy Link")
                    }
                    OutlinedButton(
                        onClick = { onShareUrl(url) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isMr) "लिंक शेअर" else "Share Link")
                    }
                }

                OutlinedButton(
                    onClick = onStopServer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isMr) "ट्रान्सफर थांबवा" else "Stop Transfer Session")
                }
            } else {
                Button(
                    onClick = onStartSendServer,
                    enabled = uiState.outgoingFiles.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("transfer_start_send_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isMr) "सुपर-फास्ट Wi-Fi सेंड सुरू करा" else "Start High-Speed Wi-Fi Send",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (uiState.outgoingFiles.isNotEmpty()) {
                OutlinedButton(
                    onClick = onSystemQuickShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("transfer_quick_share_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isMr) "Android Quick Share / Bluetooth ने पाठवा" else "Send via Android Quick Share / Bluetooth")
                }
            }
        }
    }

    // Nearby Receiver Phones Radar (Direct Push)
    val receiverPeers = uiState.discoveredPeers.filter { !it.isSenderMode }
    if (receiverPeers.isNotEmpty()) {
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isMr) "जवळचे रिसीव्हर फोन सापडले (टॅप करून पाठवा)" else "Nearby Receiver Phones Found (Tap to Send)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                receiverPeers.forEach { peer ->
                    PeerDeviceRow(
                        peer = peer,
                        actionLabel = if (isMr) "पाठवा" else "Push",
                        onClick = { onPushToPeer(peer) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiveTabContent(
    uiState: PhoneTransferUiState,
    isMr: Boolean,
    onStartReceiveServer: () -> Unit,
    onStopServer: () -> Unit,
    onUpdateManualAddress: (String) -> Unit,
    onConnectManual: () -> Unit,
    onConnectPeer: (DiscoveredPeerPhone) -> Unit,
    onDisconnectPeer: () -> Unit,
    onDownloadAll: () -> Unit,
    onCopyUrl: (String) -> Unit
) {
    // 1. AirDrop-Style Nearby Radar + Discoverable Receiver Toggle
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTint = Color(0xFF0EA5E9)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedRadarPulse(isScanning = uiState.isDiscoveringPeers || uiState.serverRunning)
            Text(
                text = if (isMr) "जवळचे फोन शोधत आहे…" else "Scanning Same Wi-Fi / Hotspot…",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (uiState.serverRunning && !uiState.serverRoleIsSender && uiState.connectionUrl != null) {
                val url = uiState.connectionUrl!!
                Text(
                    text = if (isMr) "हा फोन फाईल घेण्यासाठी तयार आहे: $url" else "This phone is ready to receive: $url",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyUrl(url) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isMr) "पत्ता कॉपी करा" else "Copy Address")
                    }
                    OutlinedButton(
                        onClick = onStopServer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isMr) "बंद करा" else "Stop")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onStartReceiveServer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("transfer_start_receive_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isMr) "हा फोन रिसीव्हर म्हणून दाखवा (Ready to Receive)" else "Make This Phone Visible to Receive")
                }
            }

            // Discovered Nearby Senders
            if (uiState.discoveredPeers.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.discoveredPeers.forEach { peer ->
                        PeerDeviceRow(
                            peer = peer,
                            actionLabel = if (isMr) "जोडा" else "Connect",
                            onClick = { onConnectPeer(peer) }
                        )
                    }
                }
            }
        }
    }

    // 2. Manual Connect via Sender IP:Port
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isMr) "किंवा दुसऱ्या फोनचा Wi-Fi पत्ता टाका" else "Or Connect Using Sender Phone's IP Address",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = uiState.manualPeerAddress,
                onValueChange = onUpdateManualAddress,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_peer_ip_input"),
                placeholder = { Text("192.168.43.1:8787") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = onConnectManual,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_connect_ip_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isMr) "फोन कनेक्ट करा" else "Connect to Sender Phone", fontWeight = FontWeight.Bold)
            }
        }
    }

    // 3. Connected Sender Manifest -> 1-Tap Download All Files!
    val manifest = uiState.connectedManifest
    if (manifest != null) {
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            accentTint = Color(0xFF10B981)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = manifest.deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${manifest.host}:${manifest.port} • ${manifest.files.size} file(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDisconnectPeer) {
                        Icon(Icons.Filled.Close, contentDescription = "Disconnect")
                    }
                }

                manifest.files.forEach { rf ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(rf.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(PhoneTransferEngine.formatFileSize(rf.sizeBytes), style = MaterialTheme.typography.labelSmall)
                    }
                }

                Button(
                    onClick = onDownloadAll,
                    enabled = manifest.files.isNotEmpty() && !uiState.progress.isActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("transfer_download_all_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isMr) "सर्व ${manifest.files.size} फाईल्स डाउनलोड करा" else "Receive All ${manifest.files.size} File(s)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceivedHistoryContent(
    files: List<ReceivedTransferFile>,
    isMr: Boolean,
    onOpenFile: (ReceivedTransferFile) -> Unit,
    onSaveDownloads: (ReceivedTransferFile) -> Unit,
    onShareFile: (ReceivedTransferFile) -> Unit,
    onDeleteFile: (ReceivedTransferFile) -> Unit
) {
    if (files.isEmpty()) {
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                Text(
                    text = if (isMr) "अजून कोणतीही फाईल आलेली नाही" else "No Received Files Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isMr) {
                        "दुसऱ्या फोनवरून पाठवलेल्या सर्व PDF, फोटो, व्हिडिओ आणि ऑडिओ फाईल्स इथे दिसतील."
                    } else {
                        "Files received from another phone will appear here and save to Downloads/PDFKrushnaShare."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    files.forEach { item ->
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.file.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${PhoneTransferEngine.formatFileSize(item.file.length())} • ${if (item.savedToDownloads) "Saved to Downloads" else item.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteFile(item) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenFile(item) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "उघडा" else "Open", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onSaveDownloads(item) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "सेव्ह" else "Save", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onShareFile(item) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMr) "शेअर" else "Share", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PeerDeviceRow(
    peer: DiscoveredPeerPhone,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(peer.displayLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${peer.host}:${peer.port}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AnimatedRadarPulse(isScanning: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val infinite = rememberInfiniteTransition(label = "radar_pulse")
    val p1 by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_ring_1"
    )
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isScanning) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                drawCircle(
                    color = primary.copy(alpha = (1f - p1) * 0.55f),
                    radius = maxR * p1,
                    style = Stroke(width = 3.dp.toPx())
                )
                val p2 = (p1 + 0.5f) % 1f
                drawCircle(
                    color = primary.copy(alpha = (1f - p2) * 0.45f),
                    radius = maxR * p2,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Radar, contentDescription = null, tint = primary, modifier = Modifier.size(24.dp))
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Transfer Link", text))
    }
}

private fun shareTextLink(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Open this link on your phone (same Wi-Fi / Hotspot) to receive files: $url")
        }
        context.startActivity(Intent.createChooser(intent, "Share Transfer Link"))
    }
}

private fun shareUrisWithSystem(context: Context, uris: List<Uri>) {
    if (uris.isEmpty()) return
    runCatching {
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Quick Share Files"))
    }
}

private fun openReceivedFile(context: Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
    }
}

private fun shareReceivedFile(context: Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }
}
