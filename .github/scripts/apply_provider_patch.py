from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
text = path.read_text(encoding='utf-8')

# Imports for the in-app provider browser.
if 'import android.webkit.WebView' not in text:
    text = text.replace(
        'import android.os.Bundle\n',
        'import android.os.Bundle\nimport android.webkit.WebResourceRequest\nimport android.webkit.WebView\nimport android.webkit.WebViewClient\n'
    )
if 'import androidx.compose.ui.viewinterop.AndroidView' not in text:
    text = text.replace(
        'import androidx.compose.ui.unit.sp\n',
        'import androidx.compose.ui.unit.sp\nimport androidx.compose.ui.viewinterop.AndroidView\n'
    )

# App-level provider setup state.
state_marker = '    var processedCompletionKeys by remember { mutableStateOf(setOf<String>()) }\n'
if 'var providerSetupUrl by remember' not in text:
    if state_marker not in text:
        raise SystemExit('App state marker not found')
    text = text.replace(
        state_marker,
        state_marker + '    var providerSetupUrl by remember { mutableStateOf<String?>(null) }\n',
        1
    )

# Show the in-app browser before other full-screen destinations.
when_marker = '        when {\n            trailerPlayback != null -> {'
if 'providerSetupUrl != null -> {' not in text:
    replacement = '''        when {
            providerSetupUrl != null -> {
                ProviderSetupWebScreen(
                    url = providerSetupUrl!!,
                    onManifestDetected = { manifestUrl ->
                        scope.launch {
                            val addon = AddonService.loadManifest(manifestUrl)
                            if (addon != null && "stream" in addon.resources) {
                                val current = AppStorage.loadAddons(context)
                                AppStorage.saveAddons(
                                    context,
                                    (current.filterNot { it.id == addon.id } + addon)
                                        .sortedBy { it.name.lowercase() }
                                )
                                providerSetupUrl = null
                            }
                        }
                    },
                    onBack = { providerSetupUrl = null }
                )
            }

            trailerPlayback != null -> {'''
    if when_marker not in text:
        raise SystemExit('Main navigation marker not found')
    text = text.replace(when_marker, replacement, 1)

# Wire provider opening into SettingsScreen.
settings_call = '''                        Destination.Settings -> SettingsScreen(
                            continueCount = continueWatchingItems.size,
                            myListCount = myList.size,
                            onClearContinueWatching = {
                                AppStorage.clearContinueWatching(context)
                                continueWatchingItems = emptyList()
                            }
                        )'''
settings_call_new = '''                        Destination.Settings -> SettingsScreen(
                            continueCount = continueWatchingItems.size,
                            myListCount = myList.size,
                            onClearContinueWatching = {
                                AppStorage.clearContinueWatching(context)
                                continueWatchingItems = emptyList()
                            },
                            onConfigureProvider = { providerSetupUrl = it }
                        )'''
if 'onConfigureProvider = { providerSetupUrl = it }' not in text:
    if settings_call not in text:
        raise SystemExit('SettingsScreen call marker not found')
    text = text.replace(settings_call, settings_call_new, 1)

# SettingsScreen callback parameter.
settings_sig = '''private fun SettingsScreen(
    continueCount: Int,
    myListCount: Int,
    onClearContinueWatching: () -> Unit
) {'''
settings_sig_new = '''private fun SettingsScreen(
    continueCount: Int,
    myListCount: Int,
    onClearContinueWatching: () -> Unit,
    onConfigureProvider: (String) -> Unit
) {'''
if 'onConfigureProvider: (String) -> Unit' not in text:
    if settings_sig not in text:
        raise SystemExit('SettingsScreen signature marker not found')
    text = text.replace(settings_sig, settings_sig_new, 1)

# Replace external-browser calls with the embedded browser.
replacements = {
'''                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aiostreams.elfhosted.com/stremio/configure"))
                        )''': '                        onConfigureProvider("https://aiostreams.elfhosted.com/stremio/configure")',
'''                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://mediafusion.elfhosted.com/app"))
                        )''': '                        onConfigureProvider("https://mediafusion.elfhosted.com/app")',
'''                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://cometnet.elfhosted.com/configure"))
                        )''': '                        onConfigureProvider("https://cometnet.elfhosted.com/configure")'
}
for old, new in replacements.items():
    text = text.replace(old, new)

# Add embedded WebView screen once.
if 'private fun ProviderSetupWebScreen(' not in text:
    insert_before = '@Composable\nprivate fun SettingsScreen('
    idx = text.find(insert_before)
    if idx < 0:
        raise SystemExit('Could not find SettingsScreen for browser insertion')

    browser = '''@Composable
private fun ProviderSetupWebScreen(
    url: String,
    onManifestDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    var webViewRef by remember(url) { mutableStateOf<WebView?>(null) }

    BackHandler {
        val view = webViewRef
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    webViewRef = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            if (target.startsWith("stremio://")) {
                                val manifest = target.replaceFirst("stremio://", "https://")
                                if (manifest.contains("manifest.json")) {
                                    onManifestDetected(manifest)
                                    return true
                                }
                            }
                            return false
                        }
                    }
                    loadUrl(url)
                }
            },
            update = { view ->
                webViewRef = view
                if (view.url.isNullOrBlank()) view.loadUrl(url)
            }
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DetailsButton(
                label = "Back",
                emphasized = false,
                onClick = {
                    val view = webViewRef
                    if (view != null && view.canGoBack()) view.goBack() else onBack()
                }
            )
            DetailsButton(
                label = "Close",
                emphasized = false,
                onClick = onBack
            )
        }
    }
}

'''
    text = text[:idx] + browser + text[idx:]

# External browser imports are no longer needed.
text = text.replace('import android.content.Intent\n', '')
text = text.replace('import android.net.Uri\n', '')

path.write_text(text, encoding='utf-8')
