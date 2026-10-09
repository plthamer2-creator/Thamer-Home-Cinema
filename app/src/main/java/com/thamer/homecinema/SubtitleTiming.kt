package com.thamer.homecinema

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

object SubtitleTiming {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Creates a temporary side-loaded subtitle with all cue timestamps shifted.
     * Positive offset = subtitles appear later. Negative offset = earlier.
     */
    suspend fun shiftedUri(
        context: Context,
        subtitle: AddonSubtitle,
        offsetMs: Long
    ): Uri? = withContext(Dispatchers.IO) {
        if (offsetMs == 0L) return@withContext Uri.parse(subtitle.url)

        val request = Request.Builder()
            .url(subtitle.url)
            .header("User-Agent", "ThamerHomeCinema/1.0")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val raw = response.body?.string() ?: return@use null
                val shifted = shiftText(raw, offsetMs)
                val extension = if (raw.trimStart().startsWith("WEBVTT", ignoreCase = true) ||
                    subtitle.url.substringBefore('?').endsWith(".vtt", ignoreCase = true)
                ) "vtt" else "srt"

                val dir = File(context.cacheDir, "shifted_subtitles").apply { mkdirs() }
                val key = (subtitle.url + offsetMs).hashCode().toUInt().toString(16)
                val file = File(dir, "subtitle_${key}_${offsetMs}.$extension")
                file.writeText(shifted, Charsets.UTF_8)
                Uri.fromFile(file)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun shiftText(text: String, offsetMs: Long): String {
        val srtPattern = Regex("(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{3})")
        return srtPattern.replace(text) { match ->
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val s = match.groupValues[3].toLongOrNull() ?: 0L
            val ms = match.groupValues[4].toLongOrNull() ?: 0L
            val original = (((h * 60 + m) * 60 + s) * 1000) + ms
            val shifted = (original + offsetMs).coerceAtLeast(0L)
            val outH = shifted / 3_600_000L
            val outM = (shifted % 3_600_000L) / 60_000L
            val outS = (shifted % 60_000L) / 1000L
            val outMs = shifted % 1000L
            val separator = if (match.value.contains(',')) ',' else '.'
            String.format(Locale.US, "%02d:%02d:%02d%c%03d", outH, outM, outS, separator, outMs)
        }
    }
}
