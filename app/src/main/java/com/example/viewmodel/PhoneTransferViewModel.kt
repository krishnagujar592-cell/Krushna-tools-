package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.PhoneTransferEngine
import com.example.model.DiscoveredPeerPhone
import com.example.model.OutgoingTransferItem
import com.example.model.ReceivedTransferFile
import com.example.model.RemotePeerManifest
import com.example.model.TransferProgressState
import com.example.model.TransferTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PhoneTransferUiState(
    val activeTab: TransferTab = TransferTab.SEND,
    val deviceName: String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim(),
    val localIp: String? = null,
    val serverRunning: Boolean = false,
    val serverRoleIsSender: Boolean = true,
    val serverPort: Int = PhoneTransferEngine.DEFAULT_PORT,
    val isDiscoveringPeers: Boolean = false,
    val outgoingFiles: List<OutgoingTransferItem> = emptyList(),
    val discoveredPeers: List<DiscoveredPeerPhone> = emptyList(),
    val connectedManifest: RemotePeerManifest? = null,
    val manualPeerAddress: String = "",
    val receivedFiles: List<ReceivedTransferFile> = emptyList(),
    val progress: TransferProgressState = TransferProgressState(),
    val statusMessage: String? = null,
    val isError: Boolean = false
) {
    val connectionUrl: String?
        get() = localIp?.let { "http://$it:$serverPort" }
}

class PhoneTransferViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val NSD_SERVICE_TYPE = "_krushnashare._tcp."
    }

    private val appContext = application.applicationContext
    private val nsdManager: NsdManager? = runCatching {
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }.getOrNull()
    private val wifiManager: WifiManager? = runCatching {
        appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    }.getOrNull()

    private val _uiState = MutableStateFlow(PhoneTransferUiState())
    val uiState: StateFlow<PhoneTransferUiState> = _uiState.asStateFlow()

    private var server: PhoneTransferEngine.LocalTransferServer? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var registeredServiceName: String? = null

    init {
        refreshNetworkAndHistory()
    }

    fun setTab(tab: TransferTab) {
        _uiState.update { it.copy(activeTab = tab, statusMessage = null, isError = false) }
        if (tab == TransferTab.HISTORY) {
            refreshReceivedHistory()
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun updateManualPeerAddress(value: String) {
        _uiState.update { it.copy(manualPeerAddress = value) }
    }

    fun refreshNetworkAndHistory() {
        viewModelScope.launch {
            val ip = withContext(Dispatchers.IO) { PhoneTransferEngine.getLocalIpv4Address() }
            val received = withContext(Dispatchers.IO) { PhoneTransferEngine.listReceivedFiles(appContext) }
            _uiState.update { it.copy(localIp = ip, receivedFiles = received) }
        }
    }

    fun refreshReceivedHistory() {
        viewModelScope.launch {
            val received = withContext(Dispatchers.IO) { PhoneTransferEngine.listReceivedFiles(appContext) }
            _uiState.update { it.copy(receivedFiles = received) }
        }
    }

    fun addOutgoingUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) {
                uris.mapNotNull { PhoneTransferEngine.inspectOutgoingUri(appContext, it) }
            }
            if (inspected.isEmpty()) {
                _uiState.update { it.copy(statusMessage = "Could not read selected file(s).", isError = true) }
                return@launch
            }
            _uiState.update { state ->
                val existingUris = state.outgoingFiles.map { it.uri }.toSet()
                val newOnes = inspected.filter { it.uri !in existingUris }
                state.copy(
                    outgoingFiles = state.outgoingFiles + newOnes,
                    statusMessage = "Added ${newOnes.size} file(s) ready to transfer!",
                    isError = false
                )
            }
        }
    }

    fun removeOutgoingItem(id: String) {
        _uiState.update { state ->
            state.copy(outgoingFiles = state.outgoingFiles.filterNot { it.id == id })
        }
    }

    fun clearOutgoingFiles() {
        _uiState.update { it.copy(outgoingFiles = emptyList()) }
    }

    // -------------------------------------------------------------------------
    // LOCAL HIGH-SPEED SERVER + NSD AUTO-DISCOVERY
    // -------------------------------------------------------------------------

    fun startTransferServer(asSender: Boolean) {
        viewModelScope.launch {
            val ip = withContext(Dispatchers.IO) { PhoneTransferEngine.getLocalIpv4Address() }
            if (ip == null) {
                _uiState.update {
                    it.copy(
                        localIp = null,
                        statusMessage = "Connect both phones to the same Wi-Fi or turn on Mobile Hotspot first!",
                        isError = true
                    )
                }
                return@launch
            }

            stopServerInternal()
            val devName = _uiState.value.deviceName
            val srv = PhoneTransferEngine.LocalTransferServer(
                context = appContext,
                deviceName = devName,
                outgoingProvider = { _uiState.value.outgoingFiles },
                onFileReceived = { file, mime ->
                    val saved = PhoneTransferEngine.saveFileToPublicDownloads(appContext, file, mime)
                    val refreshed = PhoneTransferEngine.listReceivedFiles(appContext)
                    _uiState.update { s ->
                        s.copy(
                            receivedFiles = refreshed.map {
                                if (it.file.absolutePath == file.absolutePath) it.copy(savedToDownloads = saved) else it
                            },
                            statusMessage = "Received ${file.name} (${PhoneTransferEngine.formatFileSize(file.length())})!",
                            isError = false
                        )
                    }
                },
                onFileServed = { name ->
                    _uiState.update { s ->
                        s.copy(statusMessage = "Sent $name to connected phone!", isError = false)
                    }
                }
            )

            val port = withContext(Dispatchers.IO) { srv.start(PhoneTransferEngine.DEFAULT_PORT) }
            server = srv
            registerNsdService(port = port, asSender = asSender)

            _uiState.update {
                it.copy(
                    localIp = ip,
                    serverRunning = true,
                    serverRoleIsSender = asSender,
                    serverPort = port,
                    statusMessage = if (asSender) {
                        "Ready to Send on http://$ip:$port"
                    } else {
                        "Ready to Receive on http://$ip:$port"
                    },
                    isError = false
                )
            }
        }
    }

    fun stopTransferServer() {
        stopServerInternal()
        _uiState.update {
            it.copy(
                serverRunning = false,
                statusMessage = "Transfer server stopped.",
                isError = false
            )
        }
    }

    private fun stopServerInternal() {
        unregisterNsdService()
        server?.stop()
        server = null
    }

    fun startPeerRadar() {
        val mgr = nsdManager ?: return
        if (_uiState.value.isDiscoveringPeers) return

        acquireMulticastLock()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _uiState.update { it.copy(isDiscoveringPeers = true) }
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (!service.serviceType.contains("krushnashare")) return
                if (service.serviceName == registeredServiceName) return
                resolvePeerService(service)
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                _uiState.update { s ->
                    s.copy(discoveredPeers = s.discoveredPeers.filterNot { it.serviceName == service.serviceName })
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _uiState.update { it.copy(isDiscoveringPeers = false) }
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _uiState.update { it.copy(isDiscoveringPeers = false) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _uiState.update { it.copy(isDiscoveringPeers = false) }
            }
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _uiState.update { it.copy(isDiscoveringPeers = false) }
        }
    }

    fun stopPeerRadar() {
        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null
        releaseMulticastLock()
        _uiState.update { it.copy(isDiscoveringPeers = false) }
    }

    private fun registerNsdService(port: Int, asSender: Boolean) {
        val mgr = nsdManager ?: return
        unregisterNsdService()
        val roleTag = if (asSender) "SEND" else "RECV"
        val cleanModel = Build.MODEL.replace(Regex("[^A-Za-z0-9]"), "").take(14).ifBlank { "Phone" }
        val info = NsdServiceInfo().apply {
            serviceName = "KD_${roleTag}_$cleanModel"
            serviceType = NSD_SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {
                registeredServiceName = nsdServiceInfo.serviceName
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(arg0: NsdServiceInfo) {
                registeredServiceName = null
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null
        registeredServiceName = null
    }

    @Suppress("DEPRECATION")
    private fun resolvePeerService(service: NsdServiceInfo) {
        val mgr = nsdManager ?: return
        runCatching {
            mgr.resolveService(
                service,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val host = resolved.host?.hostAddress ?: return
                        if (host == _uiState.value.localIp && resolved.port == _uiState.value.serverPort) return
                        val rawName = resolved.serviceName
                        val isSender = rawName.startsWith("KD_SEND_")
                        val label = rawName
                            .removePrefix("KD_SEND_")
                            .removePrefix("KD_RECV_")
                            .ifBlank { "Nearby Phone" }
                        val peer = DiscoveredPeerPhone(
                            serviceName = rawName,
                            displayLabel = label,
                            host = host,
                            port = resolved.port,
                            isSenderMode = isSender
                        )
                        _uiState.update { state ->
                            val without = state.discoveredPeers.filterNot { it.host == peer.host && it.port == peer.port }
                            state.copy(discoveredPeers = without + peer)
                        }
                    }
                }
            )
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("krushna_drop_mdns")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    // -------------------------------------------------------------------------
    // PEER CONNECTION, DOWNLOAD (PULL) & SEND (PUSH)
    // -------------------------------------------------------------------------

    fun connectToPeerAddress(rawAddress: String) {
        val cleaned = rawAddress.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
        if (cleaned.isBlank()) {
            _uiState.update { it.copy(statusMessage = "Enter the sender phone's IP address (e.g., 192.168.43.1:8787).", isError = true) }
            return
        }
        val host = cleaned.substringBefore(':').trim()
        val port = cleaned.substringAfter(':', "").toIntOrNull() ?: PhoneTransferEngine.DEFAULT_PORT
        connectToHostAndPort(host, port)
    }

    fun connectToHostAndPort(host: String, port: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Connecting to $host:$port…", isError = false) }
            try {
                val manifest = withContext(Dispatchers.IO) {
                    PhoneTransferEngine.fetchPeerManifest(host, port)
                }
                _uiState.update {
                    it.copy(
                        connectedManifest = manifest,
                        statusMessage = "Connected to ${manifest.deviceName} (${manifest.files.size} file(s) ready)!",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        connectedManifest = null,
                        statusMessage = "Could not reach $host:$port. Make sure both phones are on the same Wi-Fi/Hotspot.",
                        isError = true
                    )
                }
            }
        }
    }

    fun disconnectPeer() {
        _uiState.update { it.copy(connectedManifest = null) }
    }

    fun downloadAllFromConnectedPeer() {
        val manifest = _uiState.value.connectedManifest ?: return
        if (manifest.files.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No files selected on sender phone yet.", isError = true) }
            return
        }
        viewModelScope.launch {
            val totalBytes = manifest.files.sumOf { it.sizeBytes.coerceAtLeast(1L) }
            val startMillis = System.currentTimeMillis()
            var finishedBytes = 0L

            _uiState.update {
                it.copy(
                    progress = TransferProgressState(
                        isActive = true,
                        currentFileName = manifest.files.first().name,
                        completedFiles = 0,
                        totalFiles = manifest.files.size,
                        bytesTransferred = 0L,
                        totalBytes = totalBytes
                    ),
                    statusMessage = null,
                    isError = false
                )
            }

            try {
                withContext(Dispatchers.IO) {
                    manifest.files.forEachIndexed { idx, remoteFile ->
                        val savedFile = PhoneTransferEngine.downloadFileFromPeer(
                            context = appContext,
                            host = manifest.host,
                            port = manifest.port,
                            remoteFile = remoteFile
                        ) { fileBytes ->
                            val agg = finishedBytes + fileBytes
                            val elapsedSec = ((System.currentTimeMillis() - startMillis) / 1000f).coerceAtLeast(0.15f)
                            val mbps = (agg / (1024f * 1024f)) / elapsedSec
                            _uiState.update { s ->
                                s.copy(
                                    progress = s.progress.copy(
                                        currentFileName = remoteFile.name,
                                        completedFiles = idx,
                                        bytesTransferred = agg,
                                        speedMbps = mbps
                                    )
                                )
                            }
                        }
                        finishedBytes += savedFile.length().coerceAtLeast(remoteFile.sizeBytes)
                        PhoneTransferEngine.saveFileToPublicDownloads(appContext, savedFile, remoteFile.mimeType)
                    }
                }
                val refreshed = withContext(Dispatchers.IO) { PhoneTransferEngine.listReceivedFiles(appContext) }
                _uiState.update {
                    it.copy(
                        activeTab = TransferTab.HISTORY,
                        receivedFiles = refreshed,
                        progress = TransferProgressState(isActive = false),
                        statusMessage = "Received all ${manifest.files.size} file(s) & saved to Downloads/PDFKrushnaShare!",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        progress = TransferProgressState(isActive = false),
                        statusMessage = e.message ?: "Transfer interrupted. Please retry.",
                        isError = true
                    )
                }
            }
        }
    }

    fun pushOutgoingFilesToPeer(host: String, port: Int, peerLabel: String = host) {
        val items = _uiState.value.outgoingFiles
        if (items.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Please select at least 1 file to send first!", isError = true) }
            return
        }
        viewModelScope.launch {
            val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(1L) }
            val startMillis = System.currentTimeMillis()
            var finishedBytes = 0L

            _uiState.update {
                it.copy(
                    progress = TransferProgressState(
                        isActive = true,
                        currentFileName = items.first().displayName,
                        completedFiles = 0,
                        totalFiles = items.size,
                        bytesTransferred = 0L,
                        totalBytes = totalBytes
                    ),
                    statusMessage = null,
                    isError = false
                )
            }

            try {
                withContext(Dispatchers.IO) {
                    items.forEachIndexed { idx, item ->
                        PhoneTransferEngine.pushFileToPeer(
                            context = appContext,
                            host = host,
                            port = port,
                            item = item
                        ) { sentBytes ->
                            val agg = finishedBytes + sentBytes
                            val elapsedSec = ((System.currentTimeMillis() - startMillis) / 1000f).coerceAtLeast(0.15f)
                            val mbps = (agg / (1024f * 1024f)) / elapsedSec
                            _uiState.update { s ->
                                s.copy(
                                    progress = s.progress.copy(
                                        currentFileName = item.displayName,
                                        completedFiles = idx,
                                        bytesTransferred = agg,
                                        speedMbps = mbps
                                    )
                                )
                            }
                        }
                        finishedBytes += item.sizeBytes
                    }
                }
                _uiState.update {
                    it.copy(
                        progress = TransferProgressState(isActive = false),
                        statusMessage = "Sent all ${items.size} file(s) to $peerLabel!",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        progress = TransferProgressState(isActive = false),
                        statusMessage = e.message ?: "Could not send to $peerLabel.",
                        isError = true
                    )
                }
            }
        }
    }

    fun saveReceivedToDownloads(item: ReceivedTransferFile) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                PhoneTransferEngine.saveFileToPublicDownloads(appContext, item.file, item.mimeType)
            }
            _uiState.update { state ->
                state.copy(
                    receivedFiles = state.receivedFiles.map {
                        if (it.file.absolutePath == item.file.absolutePath) it.copy(savedToDownloads = saved) else it
                    },
                    statusMessage = if (saved) "Saved ${item.file.name} to Downloads/PDFKrushnaShare!" else "Use Share button to save on this Android version.",
                    isError = !saved
                )
            }
        }
    }

    fun deleteReceivedFile(file: File) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { file.delete() }
            refreshReceivedHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPeerRadar()
        stopServerInternal()
    }
}
