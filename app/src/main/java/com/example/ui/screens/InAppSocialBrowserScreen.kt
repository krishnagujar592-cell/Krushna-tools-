package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppLanguage
import com.example.model.SocialAppItem
import com.example.model.SocialAppsCatalog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private fun isAllowedWebScheme(uri: Uri?): Boolean {
    val scheme = uri?.scheme?.lowercase() ?: return false
    return scheme == "https" || scheme == "http"
}

/**
 * Full-screen In-App Social Browser so users can use Instagram, Facebook, Telegram,
 * Snapchat, WhatsApp (and other social apps) directly inside PDF Krushna Tools
 * with quick 1-tap switching, Desktop/Mobile mode toggle, cookie persistence,
 * and zero-permission file upload support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppSocialBrowserScreen(
    initialAppId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current
    val isMr = lang == AppLanguage.MARATHI

    var activeApp by remember(initialAppId) {
        mutableStateOf(SocialAppsCatalog.findById(initialAppId))
    }
    var desktopMode by remember(activeApp.id) {
        mutableStateOf(activeApp.preferDesktopMode)
    }
    var pageProgress by remember { mutableIntStateOf(0) }
    var currentPageUrl by remember(activeApp.id) { mutableStateOf(activeApp.webUrl) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Safe zero-permission file upload callback for WebView <input type="file">
    var pendingFileChooserCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileChooserCallback?.onReceiveValue(
            if (uris.isNotEmpty()) uris.toTypedArray() else null
        )
        pendingFileChooserCallback = null
    }

    fun applyUserAgentAndReload(view: WebView, useDesktop: Boolean, urlToLoad: String) {
        view.settings.userAgentString = if (useDesktop) DESKTOP_USER_AGENT else MOBILE_USER_AGENT
        view.settings.useWideViewPort = useDesktop
        view.settings.loadWithOverviewMode = useDesktop
        if (isAllowedWebScheme(Uri.parse(urlToLoad))) {
            view.loadUrl(urlToLoad)
        }
    }

    fun switchSocialApp(target: SocialAppItem) {
        activeApp = target
        desktopMode = target.preferDesktopMode
        currentPageUrl = target.webUrl
        webViewRef?.let { wv ->
            applyUserAgentAndReload(wv, target.preferDesktopMode, target.webUrl)
        }
    }

    fun openCurrentInExternalApp() {
        val safeUrl = currentPageUrl.takeIf { isAllowedWebScheme(Uri.parse(it)) } ?: activeApp.webUrl
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            context.startActivity(intent)
        }
    }

    // Intercept system back button to navigate WebView history first
    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileChooserCallback?.onReceiveValue(null)
            pendingFileChooserCallback = null
            runCatching { CookieManager.getInstance().flush() }
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    val accent = Color(activeApp.accentHex)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(glass.glassDockFill)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("inapp_social_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeApp.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text(
                                    text = activeApp.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (desktopMode) {
                                        if (isMr) "डेस्कटॉप मोड • ॲपमध्ये चालू" else "Desktop Mode • In-App"
                                    } else {
                                        if (isMr) "मोबाईल मोड • ॲपमध्ये चालू" else "Mobile Mode • In-App"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack,
                            modifier = Modifier.testTag("inapp_web_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward,
                            modifier = Modifier.testTag("inapp_web_forward_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward"
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextDesktop = !desktopMode
                                desktopMode = nextDesktop
                                webViewRef?.let { wv ->
                                    applyUserAgentAndReload(wv, nextDesktop, currentPageUrl)
                                }
                            },
                            modifier = Modifier.testTag("inapp_web_desktop_toggle")
                        ) {
                            Icon(
                                imageVector = if (desktopMode) Icons.Filled.Computer else Icons.Filled.PhoneAndroid,
                                contentDescription = if (desktopMode) "Switch to Mobile Mode" else "Switch to Desktop Mode",
                                tint = if (desktopMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.testTag("inapp_web_reload_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload"
                            )
                        }
                        IconButton(
                            onClick = ::openCurrentInExternalApp,
                            modifier = Modifier.testTag("inapp_web_open_external_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open in External App"
                            )
                        }
                    }
                )

                // Quick 1-Tap Social App Switcher Bar (Instagram, Facebook, Telegram, Snapchat, WhatsApp, ...)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("inapp_social_switcher_row"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SocialAppsCatalog.allApps, key = { it.id }) { app ->
                        val selected = app.id == activeApp.id
                        val itemAccent = Color(app.accentHex)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) itemAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { switchSocialApp(app) }
                                .testTag("switch_social_${app.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White.copy(alpha = 0.22f) else itemAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (pageProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { pageProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = accent
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("inapp_social_webview"),
                factory = { ctx ->
                    createHardenedSocialWebView(
                        context = ctx,
                        initialUrl = activeApp.webUrl,
                        useDesktop = desktopMode,
                        onProgressChanged = { p -> pageProgress = p },
                        onNavigationStateChanged = { url, back, fwd ->
                            if (!url.isNullOrBlank()) currentPageUrl = url
                            canGoBack = back
                            canGoForward = fwd
                        },
                        onRequestFileUpload = { callback ->
                            pendingFileChooserCallback?.onReceiveValue(null)
                            pendingFileChooserCallback = callback
                            fileUploadLauncher.launch(arrayOf("image/*", "video/*", "application/pdf", "*/*"))
                        }
                    ).also { webViewRef = it }
                },
                update = { view ->
                    webViewRef = view
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createHardenedSocialWebView(
    context: android.content.Context,
    initialUrl: String,
    useDesktop: Boolean,
    onProgressChanged: (Int) -> Unit,
    onNavigationStateChanged: (String?, Boolean, Boolean) -> Unit,
    onRequestFileUpload: (ValueCallback<Array<Uri>>) -> Unit
): WebView {
    return WebView(context).apply {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)

        settings.apply {
            // Required for Instagram, Facebook, Telegram Web, Snapchat Web, WhatsApp Web
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = useDesktop
            loadWithOverviewMode = useDesktop
            userAgentString = if (useDesktop) DESKTOP_USER_AGENT else MOBILE_USER_AGENT

            // Security hardening: block local file/content access and mixed content
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return true
                // Only allow http/https navigation inside the WebView; block javascript:/file:/intent: hijacks
                return !isAllowedWebScheme(uri)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onNavigationStateChanged(url, view?.canGoBack() == true, view?.canGoForward() == true)
                runCatching { CookieManager.getInstance().flush() }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                onNavigationStateChanged(url, view?.canGoBack() == true, view?.canGoForward() == true)
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(newProgress)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (filePathCallback == null) return false
                onRequestFileUpload(filePathCallback)
                return true
            }
        }

        if (isAllowedWebScheme(Uri.parse(initialUrl))) {
            loadUrl(initialUrl)
        }
    }
}
