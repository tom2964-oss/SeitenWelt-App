package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.BrowserTab
import com.example.ui.state.SeitenWeltViewModel
import com.example.ui.theme.SecureGreen

@Composable
fun BrowserScreen(
    activeTab: BrowserTab,
    tabCount: Int,
    isCurrentUrlBookmarked: Boolean,
    webViewRegistry: MutableMap<String, WebView>,
    onNavigateUrl: (String) -> Unit,
    onTabStateChanged: (
        tabId: String,
        url: String?,
        title: String?,
        progress: Int?,
        isLoading: Boolean?,
        canGoBack: Boolean?,
        canGoForward: Boolean?,
        errorMessage: String?,
        clearError: Boolean
    ) -> Unit,
    onRecordVisit: (url: String, title: String) -> Unit,
    onBookmarkClick: () -> Unit,
    onOpenTabsSheet: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onNavigateHome: () -> Unit,
    onShowCustomView: (view: View, callback: WebChromeClient.CustomViewCallback) -> Unit,
    onHideCustomView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var addressText by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    val webViewGenerations = remember { mutableStateMapOf<String, Int>() }
    val activeGeneration = webViewGenerations[activeTab.id] ?: 0
    val rendererCrashMessage = stringResource(R.string.browser_renderer_crashed)

    val activeWebView = webViewRegistry[activeTab.id]

    BackHandler {
        val wv = webViewRegistry[activeTab.id]
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onNavigateHome()
        }
    }

    DisposableEffect(activeTab.id, activeWebView) {
        activeWebView?.onResume()
        onDispose {
            activeWebView?.onPause()
        }
    }

    // Trigger explicit loads only when URL or loadNonce genuinely changed
    LaunchedEffect(activeTab.id, activeTab.url, activeTab.loadNonce, activeTab.isDesktopMode, activeGeneration) {
        if (activeTab.url.isBlank()) return@LaunchedEffect
        val wv = webViewRegistry[activeTab.id] ?: return@LaunchedEffect
        applyDesktopUserAgent(wv, activeTab.isDesktopMode)
        val lastNonce = wv.tag as? Long
        if (lastNonce != activeTab.loadNonce || wv.url.isNullOrBlank()) {
            wv.tag = activeTab.loadNonce
            wv.loadUrl(activeTab.url)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Browser Address Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val hasUrl = activeTab.url.isNotBlank()
                    val isHttps = activeTab.url.startsWith("https://", ignoreCase = true)
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        placeholder = { Text(stringResource(R.string.browser_url_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (!hasUrl || isHttps) Icons.Rounded.Lock else Icons.Rounded.Warning,
                                contentDescription = if (!hasUrl || isHttps) {
                                    stringResource(R.string.browser_secure_cd)
                                } else {
                                    stringResource(R.string.browser_insecure_cd)
                                },
                                tint = when {
                                    !hasUrl -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isHttps -> SecureGreen
                                    else -> MaterialTheme.colorScheme.tertiary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (hasUrl) {
                                IconButton(
                                    onClick = {
                                        if (activeTab.isLoading) {
                                            activeWebView?.stopLoading()
                                        } else {
                                            activeWebView?.reload()
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("browser_reload_button")
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = if (activeTab.isLoading) {
                                            stringResource(R.string.browser_stop_cd)
                                        } else {
                                            stringResource(R.string.browser_reload_cd)
                                        }
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                focusManager.clearFocus()
                                onNavigateUrl(addressText)
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_url_input")
                    )

                    IconButton(
                        onClick = onBookmarkClick,
                        enabled = hasUrl,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("browser_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isCurrentUrlBookmarked) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = stringResource(R.string.browser_bookmark_cd),
                            tint = if (isCurrentUrlBookmarked) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                if (activeTab.isLoading && activeTab.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        // WebView Content Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeTab.url.isBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.browser_empty_tab_title),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.browser_empty_tab_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val isRendererMissing = activeTab.errorMessage != null && !webViewRegistry.containsKey(activeTab.id)
                if (!isRendererMissing) {
                    androidx.compose.runtime.key(activeTab.id, activeGeneration) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                getOrCreateWebView(
                                    context = ctx,
                                    tab = activeTab,
                                    registry = webViewRegistry,
                                    onTabStateChanged = onTabStateChanged,
                                    onRecordVisit = onRecordVisit,
                                    onRendererGone = { crashedTabId ->
                                        onHideCustomView()
                                        webViewGenerations[crashedTabId] =
                                            (webViewGenerations[crashedTabId] ?: 0) + 1
                                        onTabStateChanged(
                                            crashedTabId,
                                            null,
                                            null,
                                            100,
                                            false,
                                            false,
                                            false,
                                            rendererCrashMessage,
                                            false
                                        )
                                    },
                                    onShowCustomView = onShowCustomView,
                                    onHideCustomView = onHideCustomView
                                )
                            },
                            update = { wv ->
                                applyDesktopUserAgent(wv, activeTab.isDesktopMode)
                            }
                        )
                    }
                }
            }

            if (activeTab.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.browser_error_loading),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeTab.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                onTabStateChanged(
                                    activeTab.id, null, null, null, null, null, null, null, true
                                )
                                val existing = webViewRegistry[activeTab.id]
                                if (existing != null) {
                                    existing.reload()
                                } else {
                                    webViewGenerations[activeTab.id] =
                                        (webViewGenerations[activeTab.id] ?: 0) + 1
                                }
                            },
                            modifier = Modifier.testTag("browser_retry_button")
                        ) {
                            Text(stringResource(R.string.browser_retry))
                        }
                    }
                }
            }
        }

        // Bottom Browser Controls Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { activeWebView?.goBack() },
                        enabled = activeTab.canGoBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("browser_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.browser_back_cd)
                        )
                    }

                    IconButton(
                        onClick = { activeWebView?.goForward() },
                        enabled = activeTab.canGoForward,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("browser_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.browser_forward_cd)
                        )
                    }

                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("browser_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.browser_home_cd)
                        )
                    }

                    IconButton(
                        onClick = onOpenTabsSheet,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("browser_tabs_button")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface),
                            color = Color.Transparent,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tabCount.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("browser_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.browser_more_cd)
                            )
                        }

                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.browser_desktop_mode)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Computer, contentDescription = null)
                                },
                                trailingIcon = {
                                    Checkbox(
                                        checked = activeTab.isDesktopMode,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onToggleDesktopMode()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.browser_share_link)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Share, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    shareUrl(context, activeTab.url, activeTab.title)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.browser_open_external)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    openExternalUrl(context, activeTab.url)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun getOrCreateWebView(
    context: Context,
    tab: BrowserTab,
    registry: MutableMap<String, WebView>,
    onTabStateChanged: (
        tabId: String,
        url: String?,
        title: String?,
        progress: Int?,
        isLoading: Boolean?,
        canGoBack: Boolean?,
        canGoForward: Boolean?,
        errorMessage: String?,
        clearError: Boolean
    ) -> Unit,
    onRecordVisit: (url: String, title: String) -> Unit,
    onRendererGone: (tabId: String) -> Unit,
    onShowCustomView: (view: View, callback: WebChromeClient.CustomViewCallback) -> Unit,
    onHideCustomView: () -> Unit
): WebView {
    registry[tab.id]?.let { existing ->
        (existing.parent as? ViewGroup)?.removeView(existing)
        return existing
    }

    val webView = WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        tag = tab.loadNonce
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        applyDesktopUserAgent(this, tab.isDesktopMode)

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                return if (scheme == "http" || scheme == "https") {
                    false
                } else {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: Exception) {
                    }
                    true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (registry[tab.id] !== view) return
                onTabStateChanged(
                    tab.id,
                    url,
                    null,
                    10,
                    true,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false,
                    null,
                    true
                )
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (registry[tab.id] !== view) return
                val finalUrl = url ?: tab.url
                val finalTitle = view?.title ?: SeitenWeltViewModel.extractHost(finalUrl)
                onTabStateChanged(
                    tab.id,
                    finalUrl,
                    finalTitle,
                    100,
                    false,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false,
                    null,
                    false
                )
                onRecordVisit(finalUrl, finalTitle)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (registry[tab.id] !== view) return
                if (request?.isForMainFrame == true) {
                    onTabStateChanged(
                        tab.id,
                        request.url?.toString(),
                        null,
                        100,
                        false,
                        view?.canGoBack() ?: false,
                        view?.canGoForward() ?: false,
                        error?.description?.toString() ?: "Verbindungsfehler",
                        false
                    )
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.didCrash() ?: false
                } else {
                    false
                }
                Log.w("BrowserScreen", "WebView renderer process terminated (didCrash=$didCrash)")
                if (view != null) {
                    view.stopLoading()
                    (view.parent as? ViewGroup)?.removeView(view)
                    val affectedIds = registry.entries.filter { it.value === view }.map { it.key }
                    affectedIds.forEach { registry.remove(it) }
                    view.destroy()
                    affectedIds.ifEmpty { listOf(tab.id) }.forEach { onRendererGone(it) }
                } else {
                    registry.remove(tab.id)
                    onRendererGone(tab.id)
                }
                return true
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (registry[tab.id] !== view) return
                onTabStateChanged(
                    tab.id,
                    null,
                    null,
                    newProgress,
                    newProgress < 100,
                    view?.canGoBack(),
                    view?.canGoForward(),
                    null,
                    false
                )
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (registry[tab.id] !== view) return
                if (!title.isNullOrBlank()) {
                    onTabStateChanged(tab.id, null, title, null, null, null, null, null, false)
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || callback == null) return
                onShowCustomView(view, callback)
            }

            override fun onHideCustomView() {
                onHideCustomView()
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request == null) return
                val protectedMedia = request.resources
                    ?.filter { it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID }
                    ?.toTypedArray()
                if (!protectedMedia.isNullOrEmpty()) {
                    request.grant(protectedMedia)
                } else {
                    request.deny()
                }
            }
        }

        if (tab.url.isNotBlank()) {
            loadUrl(tab.url)
        }
    }

    registry[tab.id] = webView
    return webView
}

private fun applyDesktopUserAgent(webView: WebView, desktopMode: Boolean) {
    val defaultUa = WebSettings.getDefaultUserAgent(webView.context)
        .replace("; wv", "")
        .replace(Regex("Version/\\d+\\.\\d+\\s+"), "")
    val desktopUa = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    val targetUa = if (desktopMode) desktopUa else defaultUa
    if (webView.settings.userAgentString != targetUa) {
        webView.settings.userAgentString = targetUa
    }
    CookieManager.getInstance().flush()
}
fun shareUrl(context: Context, url: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, url)
    }
    try {
        context.startActivity(Intent.createChooser(intent, title))
    } catch (_: Exception) {
    }
}

fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}
