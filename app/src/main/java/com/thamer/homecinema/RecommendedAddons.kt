package com.thamer.homecinema

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlinx.coroutines.launch

/**
 * Settings section listing the addons that ship with the app.
 * - Torrentio can be linked to Real-Debrid in one step from the API key.
 * - Every other source addon opens its own configure page inside the app;
 *   its Install button is intercepted and the addon is saved automatically.
 */
@Composable
internal fun RecommendedAddonsSection(
    installedAddons: List<InstalledAddon>,
    busy: Boolean,
    onConfigure: (String) -> Unit,
    onBusy: (Boolean) -> Unit,
    onStatus: (String?) -> Unit,
    onAddonsChanged: (List<InstalledAddon>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rdKey by remember { mutableStateOf("") }
    var keyFocused by remember { mutableStateOf(false) }

    var phoneReceiver by remember { mutableStateOf<PhoneKeyReceiver?>(null) }
    var phoneUrl by remember { mutableStateOf<String?>(null) }

    fun linkTorrentio(key: String) {
        onBusy(true)
        onStatus("Checking the Real-Debrid key…")
        scope.launch {
            if (!AddonCatalog.isValidRealDebridKey(key)) {
                onStatus("Real-Debrid rejected this key. Copy it again from real-debrid.com/apitoken.")
                onBusy(false)
                return@launch
            }
            onStatus("Linking Torrentio to Real-Debrid…")
            val addon = AddonService.loadManifest(AddonCatalog.torrentioManifestFor(key))
            if (addon == null) {
                onStatus("Torrentio did not respond. Try again in a minute.")
            } else {
                // Replace any older Torrentio copy (e.g. one with a previous key).
                val withoutOld = installedAddons.filterNot { "torrentio" in it.id.lowercase() }
                val updated = (withoutOld + addon).sortedBy { it.name.lowercase() }
                AppStorage.saveAddons(context, updated)
                onAddonsChanged(updated)
                rdKey = ""
                onStatus("Torrentio linked to Real-Debrid ✓")
            }
            onBusy(false)
        }
    }

    // While the QR panel is open, wait for the key from the phone.
    androidx.compose.runtime.LaunchedEffect(phoneReceiver) {
        val receiver = phoneReceiver ?: return@LaunchedEffect
        val key = receiver.awaitKey()
        receiver.stop()
        phoneReceiver = null
        phoneUrl = null
        if (!key.isNullOrBlank()) linkTorrentio(key)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { phoneReceiver?.stop() }
    }

    fun save(addon: InstalledAddon) {
        val updated = (installedAddons.filterNot { it.id == addon.id } + addon)
            .sortedBy { it.name.lowercase() }
        AppStorage.saveAddons(context, updated)
        onAddonsChanged(updated)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Built-in addons",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFD7DEE6)
        )
        Text(
            text = "Link Torrentio to Real-Debrid in one step below. For the others press Configure, " +
                "choose Real-Debrid, paste your key and press Install on their page; the app saves it automatically.",
            fontSize = 12.sp,
            color = Color(0xFF8C97A3),
            modifier = Modifier.width(760.dp)
        )

        // One-step Torrentio + Real-Debrid
        Row(
            modifier = Modifier.width(760.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF171D24))
                    .border(
                        width = if (keyFocused) 2.dp else 0.dp,
                        color = if (keyFocused) Color(0xFF8FE3CF) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = rdKey,
                    onValueChange = { rdKey = it.trim() },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { keyFocused = it.isFocused },
                    decorationBox = { inner ->
                        if (rdKey.isBlank()) {
                            Text(
                                text = "Real-Debrid API key (real-debrid.com/apitoken)",
                                fontSize = 14.sp,
                                color = Color(0xFF8C97A3)
                            )
                        }
                        inner()
                    }
                )
            }
            DetailsButton(
                emphasized = false,
                label = if (busy) "Linking…" else "Link Torrentio",
                enabled = !busy && rdKey.length >= 20,
                onClick = { linkTorrentio(rdKey) }
            )
            DetailsButton(
                emphasized = true,
                label = if (phoneUrl != null) "Close QR" else "From phone (QR)",
                enabled = !busy,
                onClick = {
                    if (phoneReceiver != null) {
                        phoneReceiver?.stop()
                        phoneReceiver = null
                        phoneUrl = null
                    } else {
                        val receiver = PhoneKeyReceiver()
                        val url = runCatching { receiver.start() }.getOrNull()
                        if (url == null) {
                            onStatus("The TV is not on a network the phone can reach.")
                        } else {
                            phoneUrl = url
                            phoneReceiver = receiver
                            onStatus(null)
                        }
                    }
                }
            )
        }

        phoneUrl?.let { url ->
            val qr = remember(url) { PhoneKeyReceiver.qrBitmap(url).asImageBitmap() }
            Row(
                modifier = Modifier
                    .width(760.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF12161C))
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = qr,
                    contentDescription = "QR code to enter the key from your phone",
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Scan with your phone camera", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(
                        "1. The phone must be on the same Wi-Fi as the TV.\n" +
                            "2. Paste your Real-Debrid API key on the page that opens.\n" +
                            "3. Press Send. Torrentio is linked here automatically.",
                        fontSize = 13.sp,
                        color = Color(0xFFB8C2CC)
                    )
                    Text(url, fontSize = 12.sp, color = Color(0xFF8FE3CF))
                    Text("Waiting for the phone…", fontSize = 12.sp, color = Color(0xFF8C97A3))
                }
            }
        }

        AddonCatalog.addons.forEach { entry ->
            val installed = AddonCatalog.installedCopy(entry, installedAddons)
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name + if (installed != null) "  ✓" else "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = entry.tags.joinToString(" · ") + " — " + entry.description,
                        fontSize = 11.sp,
                        color = Color(0xFF8C97A3)
                    )
                }
                val configureUrl = entry.configureUrl
                val defaultUrl = entry.defaultManifestUrl
                when {
                    configureUrl != null -> DetailsButton(
                        emphasized = false,
                        label = if (installed != null) "Reconfigure" else "Configure",
                        enabled = !busy,
                        onClick = { onConfigure(configureUrl) }
                    )
                    defaultUrl != null && installed == null -> DetailsButton(
                        emphasized = false,
                        label = "Install",
                        enabled = !busy,
                        onClick = {
                            onBusy(true)
                            scope.launch {
                                val addon = AddonService.loadManifest(defaultUrl)
                                if (addon != null) save(addon)
                                onStatus(if (addon != null) "Installed: ${addon.name}" else "Could not install ${entry.name}.")
                                onBusy(false)
                            }
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
