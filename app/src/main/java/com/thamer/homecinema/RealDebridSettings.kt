package com.thamer.homecinema

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import kotlinx.coroutines.launch

@Composable
fun RealDebridSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(AppStorage.loadRealDebridSession(context)) }
    var deviceCode by remember { mutableStateOf<RealDebridDeviceCode?>(null) }
    var user by remember { mutableStateOf<RealDebridUser?>(null) }
    var summary by remember { mutableStateOf<RealDebridLibrarySummary?>(null) }
    var libraryItems by remember { mutableStateOf<List<RealDebridLibraryItem>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(session) {
        val current = session ?: return@LaunchedEffect
        var active = current

        if (active.expiresAtMs > 0L && System.currentTimeMillis() >= active.expiresAtMs - 60_000L) {
            RealDebridService.refreshSession(active)?.let {
                active = it
                session = it
                AppStorage.saveRealDebridSession(context, it)
            }
        }

        user = RealDebridService.user(active)
        summary = RealDebridService.librarySummary(active)
        libraryItems = RealDebridService.libraryItems(active)
    }

    Column(modifier = Modifier.width(760.dp)) {
        Text(
            text = "Real-Debrid",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )

        Spacer(Modifier.height(6.dp))

        if (session == null) {
            Text(
                text = "Connect your account using Real-Debrid's official device authorization.",
                fontSize = 13.sp,
                color = CinemaMuted
            )

            Spacer(Modifier.height(12.dp))

            if (deviceCode == null) {
                RdButton(
                    label = if (busy) "Preparing..." else "Connect Real-Debrid",
                    emphasized = true,
                    enabled = !busy,
                    onClick = {
                        busy = true
                        status = null
                        scope.launch {
                            deviceCode = RealDebridService.startDeviceAuth()
                            status = if (deviceCode == null) {
                                "Could not start Real-Debrid authorization."
                            } else {
                                "Enter the code below on the Real-Debrid device page."
                            }
                            busy = false
                        }
                    }
                )
            } else {
                val code = deviceCode!!
                Text(
                    text = "Code: ${code.userCode}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = code.verificationUrl,
                    fontSize = 13.sp,
                    color = CinemaSilver
                )
                Spacer(Modifier.height(10.dp))

                Row {
                    RdButton(
                        label = "Open Device Page",
                        emphasized = true,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(code.verificationUrl))
                                )
                            }
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    RdButton(
                        label = if (busy) "Checking..." else "I've Authorized",
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val newSession = RealDebridService.finishDeviceAuth(code)
                                if (newSession == null) {
                                    status = "Authorization is not complete yet. Finish it on the device page, then try again."
                                } else {
                                    session = newSession
                                    AppStorage.saveRealDebridSession(context, newSession)
                                    deviceCode = null
                                    status = "Real-Debrid connected."
                                }
                                busy = false
                            }
                        }
                    )
                }
            }
        } else {
            val account = user
            Text(
                text = if (account != null) {
                    "${account.username} · ${account.accountType.uppercase()}"
                } else {
                    "Connected"
                },
                fontSize = 14.sp,
                color = CinemaSilver
            )

            account?.expiration?.let {
                Text(
                    text = "Premium until: $it",
                    fontSize = 12.sp,
                    color = CinemaMuted
                )
            }

            summary?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Downloads: ${it.downloads} · Torrents: ${it.torrents}",
                    fontSize = 12.sp,
                    color = CinemaMuted
                )
            }

            if (libraryItems.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Recent Real-Debrid library",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(6.dp))

                libraryItems.take(5).forEach { item ->
                    Text(
                        text = item.type + " · " + item.title +
                            (item.status?.let { " · " + it } ?: ""),
                        fontSize = 11.sp,
                        color = CinemaMuted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            RdButton(
                label = "Disconnect",
                onClick = {
                    session = null
                    user = null
                    summary = null
                    libraryItems = emptyList()
                    AppStorage.saveRealDebridSession(context, null)
                    status = "Real-Debrid disconnected."
                }
            )
        }

        status?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = it,
                fontSize = 12.sp,
                color = CinemaMuted
            )
        }
    }
}

@Composable
private fun RdButton(
    label: String,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    !enabled -> Color(0xFF171C22)
                    focused -> CinemaWhite
                    emphasized -> Color(0xFFD7DCE2)
                    else -> Color(0xFF222A32)
                }
            )
            .onFocusChanged { focused = enabled && it.isFocused }
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> Color(0xFF68717A)
                focused || emphasized -> CinemaBlack
                else -> CinemaWhite
            }
        )
    }
}
