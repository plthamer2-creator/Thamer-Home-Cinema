package com.thamer.homecinema

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.security.SecureRandom
import kotlin.coroutines.coroutineContext

/**
 * Lets the user type a long key on the phone instead of the TV remote.
 * The TV opens a tiny web page on the home network, shows it as a QR code,
 * and waits for one submission. A random one-time token in the address
 * stops other devices on the network from sending a key. The server stops
 * as soon as a key arrives or the screen is closed.
 */
class PhoneKeyReceiver {
    private val token: String = ByteArray(9).also { SecureRandom().nextBytes(it) }
        .joinToString("") { "%02x".format(it) }
    private var server: ServerSocket? = null

    /** Opens the server and returns the address to show, or null if offline. */
    fun start(): String? {
        val ip = localIpv4() ?: return null
        val socket = ServerSocket(0).apply { soTimeout = 1000 }
        server = socket
        return "http://$ip:${socket.localPort}/$token"
    }

    /** Suspends until the phone submits a key (or the coroutine is cancelled). */
    suspend fun awaitKey(): String? = withContext(Dispatchers.IO) {
        val socket = server ?: return@withContext null
        while (coroutineContext.isActive && !socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (_: SocketTimeoutException) {
                continue
            } catch (_: Exception) {
                break
            }
            val key = runCatching { handle(client) }.getOrNull()
            runCatching { client.close() }
            if (!key.isNullOrBlank()) return@withContext key
        }
        null
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
    }

    private fun handle(client: Socket): String? {
        client.soTimeout = 5000
        val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
        val requestLine = reader.readLine() ?: return null
        val parts = requestLine.split(" ")
        if (parts.size < 2) return null
        val method = parts[0]
        val path = parts[1].substringBefore("?")

        var contentLength = 0
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
            }
        }

        if (path != "/$token") {
            respond(client, 404, "<h3>Not found</h3>")
            return null
        }

        if (method == "POST") {
            val body = CharArray(contentLength.coerceIn(0, 4096))
            var read = 0
            while (read < body.size) {
                val n = reader.read(body, read, body.size - read)
                if (n < 0) break
                read += n
            }
            val form = String(body, 0, read)
            val key = form.split("&")
                .map { it.split("=", limit = 2) }
                .firstOrNull { it.firstOrNull() == "key" }
                ?.getOrNull(1)
                ?.let { URLDecoder.decode(it, "UTF-8").trim() }
                .orEmpty()
            return if (key.length >= 20) {
                respond(client, 200, page(done = true))
                key
            } else {
                respond(client, 200, page(done = false, error = "That does not look like a Real-Debrid key."))
                null
            }
        }

        respond(client, 200, page(done = false))
        return null
    }

    private fun respond(client: Socket, status: Int, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 $status OK\r\n" +
            "Content-Type: text/html; charset=utf-8\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        client.getOutputStream().apply {
            write(head.toByteArray(Charsets.US_ASCII))
            write(bytes)
            flush()
        }
    }

    private fun page(done: Boolean, error: String? = null): String {
        val body = if (done) {
            """<div class="ok">✓ تم الإرسال — Key sent</div>
               <p>ارجع للشاشة، التطبيق يربط Torrentio الآن.<br>You can close this page.</p>"""
        } else {
            """<h2>Home Cinema</h2>
               <p>الصق مفتاح Real-Debrid الخاص<br>Paste your Real-Debrid API key</p>
               <p class="hint">real-debrid.com/apitoken</p>
               ${if (error != null) "<p class=\"err\">$error</p>" else ""}
               <form method="POST">
                 <input name="key" autocomplete="off" autocapitalize="off" spellcheck="false" placeholder="API key">
                 <button type="submit">إرسال · Send</button>
               </form>"""
        }
        return """<!doctype html><html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Home Cinema</title>
<style>
body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;
background:#07080C;color:#E8EDF2;font-family:system-ui,-apple-system,sans-serif;text-align:center}
main{width:min(92vw,420px);padding:28px}
h2{margin:0 0 12px;color:#8FE3CF}
p{line-height:1.6;color:#B8C2CC}
.hint{font-size:13px;color:#7D8893}
input{width:100%;box-sizing:border-box;padding:14px;margin:10px 0;border-radius:10px;border:1px solid #2A333D;
background:#12161C;color:#fff;font-size:16px}
button{width:100%;padding:14px;border:0;border-radius:10px;background:#8FE3CF;color:#07080C;font-size:17px;font-weight:600}
.ok{font-size:22px;color:#8FE3CF;margin-bottom:8px}
.err{color:#FF8A80}
</style></head><body><main>$body</main></body></html>"""
    }

    companion object {
        fun localIpv4(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()

        fun qrBitmap(text: String, size: Int = 512): Bitmap {
            val matrix = QRCodeWriter().encode(
                text,
                BarcodeFormat.QR_CODE,
                size,
                size,
                mapOf(EncodeHintType.MARGIN to 1)
            )
            val pixels = IntArray(size * size) { i ->
                if (matrix[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
            return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        }
    }
}
