package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class InstalledAddon(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val manifestUrl: String,
    val baseUrl: String,
    val resources: Set<String>,
    val types: Set<String>,
    val idPrefixes: Set<String>,
    val enabled: Boolean = true,
    val priority: Int = 100
)

data class AddonStream(
    val addonName: String,
    val name: String,
    val title: String,
    val url: String? = null,
    val externalUrl: String? = null,
    val youtubeId: String? = null,
    val requestHeaders: Map<String, String> = emptyMap(),
    val sourceKind: String = "direct",
    val resolution: Int = 0,
    val hdr: String? = null,
    val codec: String? = null,
    val audio: String? = null,
    val sizeBytes: Long? = null,
    val language: String? = null,
    val rdCached: Boolean = false,
    val rdDownload: Boolean = false
) {
    val qualityLabel: String
        get() = when {
            resolution >= 2160 -> "4K"
            resolution >= 1440 -> "1440p"
            resolution >= 1080 -> "1080p"
            resolution >= 720 -> "720p"
            resolution > 0 -> "${resolution}p"
            else -> "Auto"
        }

    val sourceTypeLabel: String
        get() = when {
            rdCached -> "RD+"
            rdDownload -> "RD download"
            else -> addonName
        }

    val sizeLabel: String?
        get() = sizeBytes?.let { bytes ->
            val gb = bytes.toDouble() / 1024.0 / 1024.0 / 1024.0
            if (gb >= 1.0) String.format(java.util.Locale.US, "%.2f GB", gb)
            else String.format(java.util.Locale.US, "%.0f MB", bytes.toDouble() / 1024.0 / 1024.0)
        }

    val playableInApp: Boolean
        get() = !url.isNullOrBlank() || !youtubeId.isNullOrBlank()

    val technicalLabel: String
        get() = listOfNotNull(
            qualityLabel,
            hdr,
            codec,
            audio,
            sizeLabel,
            language
        ).distinct().joinToString(" · ")
}

data class AddonSubtitle(
    val addonName: String,
    val id: String,
    val url: String,
    val language: String,
    val label: String
)

data class ProviderCatalogItem(
    val id: String,
    val name: String,
    val manifestUrl: String,
    val description: String
)

object AddonService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    suspend fun fetchOfficialStreamingCatalog(): List<ProviderCatalogItem> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://raw.githubusercontent.com/Stremio/stremio-official-addons/master/index.json")
                .header("accept", "application/json")
                .build()

            return@withContext try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val array = JSONArray(response.body?.string().orEmpty())
                    buildList {
                        for (i in 0 until array.length()) {
                            val entry = array.optJSONObject(i) ?: continue
                            val manifest = entry.optJSONObject("manifest") ?: continue
                            val flags = entry.optJSONObject("flags")
                            if (flags?.optBoolean("protected", false) == true) continue

                            val resources = manifest.optJSONArray("resources")
                            var supportsStream = false
                            if (resources != null) {
                                for (j in 0 until resources.length()) {
                                    when (val resource = resources.opt(j)) {
                                        is String -> if (resource == "stream") supportsStream = true
                                        is JSONObject -> if (resource.optString("name") == "stream") supportsStream = true
                                    }
                                }
                            }
                            if (!supportsStream) continue

                            val transportUrl = entry.optString("transportUrl")
                                .takeIf { it.startsWith("https://") }
                                ?: continue

                            add(
                                ProviderCatalogItem(
                                    id = manifest.optString("id"),
                                    name = manifest.optString("name").ifBlank {
                                        manifest.optString("id")
                                    },
                                    manifestUrl = transportUrl,
                                    description = manifest.optString("description")
                                )
                            )
                        }
                    }.distinctBy { it.id }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun loadManifest(url: String): InstalledAddon? = withContext(Dispatchers.IO) {
        val manifestUrl = normalizeManifestUrl(url) ?: return@withContext null
        val request = Request.Builder()
            .url(manifestUrl)
            .header("accept", "application/json")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val json = JSONObject(body)

                val id = json.optString("id").takeIf { it.isNotBlank() } ?: return@use null
                val name = json.optString("name").takeIf { it.isNotBlank() } ?: id
                val version = json.optString("version").ifBlank { "1.0.0" }
                val description = json.optString("description")
                val baseUrl = manifestUrl.removeSuffix("/manifest.json")

                val resources = mutableSetOf<String>()
                val resourcesArray = json.optJSONArray("resources")
                if (resourcesArray != null) {
                    for (i in 0 until resourcesArray.length()) {
                        when (val entry = resourcesArray.opt(i)) {
                            is String -> resources.add(entry)
                            is JSONObject -> entry.optString("name").takeIf { it.isNotBlank() }?.let(resources::add)
                        }
                    }
                }

                val types = mutableSetOf<String>()
                val typesArray = json.optJSONArray("types")
                if (typesArray != null) {
                    for (i in 0 until typesArray.length()) {
                        typesArray.optString(i).takeIf { it.isNotBlank() }?.let(types::add)
                    }
                }

                val prefixes = mutableSetOf<String>()
                val prefixesArray = json.optJSONArray("idPrefixes")
                if (prefixesArray != null) {
                    for (i in 0 until prefixesArray.length()) {
                        prefixesArray.optString(i).takeIf { it.isNotBlank() }?.let(prefixes::add)
                    }
                }

                InstalledAddon(
                    id = id,
                    name = name,
                    version = version,
                    description = description,
                    manifestUrl = manifestUrl,
                    baseUrl = baseUrl,
                    resources = resources,
                    types = types,
                    idPrefixes = prefixes
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchStreams(
        addon: InstalledAddon,
        mediaType: String,
        externalId: String
    ): List<AddonStream> = withContext(Dispatchers.IO) {
        if ("stream" !in addon.resources) return@withContext emptyList()

        val primaryType = if (mediaType == "tv") "series" else "movie"
        val candidateTypes = buildList {
            add(primaryType)
            if (mediaType == "tv") add("tv")
        }.distinct()

        if (
            addon.types.isNotEmpty() &&
            candidateTypes.none { it in addon.types }
        ) {
            return@withContext emptyList()
        }

        if (
            addon.idPrefixes.isNotEmpty() &&
            addon.idPrefixes.none { externalId.startsWith(it) }
        ) {
            return@withContext emptyList()
        }

        val rawId = externalId
            .split(":")
            .joinToString(":") { part ->
                URLEncoder.encode(part, "UTF-8").replace("+", "%20")
            }
        val encodedWholeId = URLEncoder.encode(externalId, "UTF-8").replace("+", "%20")

        val candidateUrls = buildList {
            candidateTypes.forEach { type ->
                add("${addon.baseUrl}/stream/$type/$rawId.json")
                if (encodedWholeId != rawId) {
                    add("${addon.baseUrl}/stream/$type/$encodedWholeId.json")
                }
            }
        }.distinct()

        val allStreams = mutableListOf<AddonStream>()

        for (url in candidateUrls) {
            val request = Request.Builder()
                .url(url)
                .header("accept", "application/json")
                .build()

            val parsed = try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList<AddonStream>()
                    val root = JSONObject(response.body?.string().orEmpty())
                    val streams = root.optJSONArray("streams") ?: return@use emptyList<AddonStream>()

                    buildList {
                        for (i in 0 until streams.length()) {
                            val item = streams.optJSONObject(i) ?: continue

                            val directUrl = item.optString("url")
                                .takeIf { it.startsWith("https://") || it.startsWith("http://") }
                            val externalUrl = item.optString("externalUrl")
                                .takeIf { it.startsWith("https://") || it.startsWith("http://") }
                            val youtubeId = item.optString("ytId")
                                .takeIf { it.isNotBlank() }

                            if (directUrl == null && externalUrl == null && youtubeId == null) {
                                continue
                            }

                            val name = item.optString("name").ifBlank { addon.name }
                            val title = item.optString("title").ifBlank {
                                item.optString("description").ifBlank { "Stream" }
                            }
                            val parsedMeta = parseStreamMetadata(name + " " + title)

                            val headers = mutableMapOf<String, String>()
                            item.optJSONObject("behaviorHints")
                                ?.optJSONObject("proxyHeaders")
                                ?.optJSONObject("request")
                                ?.let { headersJson ->
                                    val keys = headersJson.keys()
                                    while (keys.hasNext()) {
                                        val key = keys.next()
                                        val value = headersJson.optString(key)
                                        if (value.isNotBlank()) headers[key] = value
                                    }
                                }

                            add(
                                AddonStream(
                                    addonName = addon.name,
                                    name = name,
                                    title = title,
                                    url = directUrl,
                                    externalUrl = externalUrl,
                                    youtubeId = youtubeId,
                                    requestHeaders = headers,
                                    sourceKind = when {
                                        directUrl != null -> "direct"
                                        youtubeId != null -> "youtube"
                                        else -> "external"
                                    },
                                    resolution = parsedMeta.resolution,
                                    hdr = parsedMeta.hdr,
                                    codec = parsedMeta.codec,
                                    audio = parsedMeta.audio,
                                    sizeBytes = parsedMeta.sizeBytes,
                                    language = parsedMeta.language,
                                    rdCached = parsedMeta.rdCached,
                                    rdDownload = parsedMeta.rdDownload
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }

            allStreams += parsed
        }

        allStreams
            .distinctBy { it.url ?: it.externalUrl ?: it.youtubeId ?: it.title }
            .sortedWith(
                compareByDescending<AddonStream> { it.rdCached }
                    .thenByDescending { it.resolution }
                    .thenByDescending { it.hdr != null }
                    .thenByDescending { it.sizeBytes ?: 0L }
                    .thenBy { it.rdDownload }
            )
    }

    suspend fun fetchSubtitles(
        addon: InstalledAddon,
        mediaType: String,
        externalId: String
    ): List<AddonSubtitle> = withContext(Dispatchers.IO) {
        if ("subtitles" !in addon.resources) return@withContext emptyList()

        val addonType = if (mediaType == "tv") "series" else "movie"
        if (addon.types.isNotEmpty() && addonType !in addon.types) return@withContext emptyList()

        val encodedId = externalId
            .split(":")
            .joinToString(":") { part ->
                URLEncoder.encode(part, "UTF-8").replace("+", "%20")
            }

        val url = "${addon.baseUrl}/subtitles/$addonType/$encodedId.json"
        val request = Request.Builder()
            .url(url)
            .header("accept", "application/json")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val root = JSONObject(response.body?.string().orEmpty())
                val array = root.optJSONArray("subtitles") ?: return@use emptyList()

                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val subtitleUrl = item.optString("url")
                            .takeIf { it.startsWith("https://") || it.startsWith("http://") }
                            ?: continue
                        val lang = item.optString("lang").ifBlank {
                            item.optString("language").ifBlank { "und" }
                        }
                        add(
                            AddonSubtitle(
                                addonName = addon.name,
                                id = item.optString("id").ifBlank { "${addon.id}-$i" },
                                url = subtitleUrl,
                                language = lang,
                                label = item.optString("name").ifBlank { lang.uppercase() }
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private data class ParsedStreamMetadata(
        val resolution: Int,
        val hdr: String?,
        val codec: String?,
        val audio: String?,
        val sizeBytes: Long?,
        val language: String?,
        val rdCached: Boolean,
        val rdDownload: Boolean
    )

    private fun parseStreamMetadata(raw: String): ParsedStreamMetadata {
        val text = raw.lowercase()
        val resolution = when {
            "2160p" in text || "4k" in text -> 2160
            "1440p" in text -> 1440
            "1080p" in text -> 1080
            "720p" in text -> 720
            "480p" in text -> 480
            else -> 0
        }

        val hdr = when {
            "dolby vision" in text || "dv " in text || ".dv." in text -> "Dolby Vision"
            "hdr10+" in text -> "HDR10+"
            "hdr10" in text -> "HDR10"
            "hdr" in text -> "HDR"
            else -> null
        }

        val codec = when {
            "av1" in text -> "AV1"
            "hevc" in text || "h265" in text || "x265" in text -> "HEVC"
            "h264" in text || "x264" in text || "avc" in text -> "H.264"
            else -> null
        }

        val audio = when {
            "atmos" in text -> "Atmos"
            "truehd" in text -> "TrueHD"
            "dts-hd" in text || "dtshd" in text -> "DTS-HD"
            "dts" in text -> "DTS"
            "eac3" in text || "e-ac-3" in text -> "E-AC-3"
            "aac" in text -> "AAC"
            else -> null
        }

        val language = when {
            "arabic" in text || " ar " in " $text " || "🇸🇦" in raw -> "AR"
            "english" in text || " en " in " $text " || "🇬🇧" in raw || "🇺🇸" in raw -> "EN"
            "french" in text || " vostfr" in text || "🇫🇷" in raw -> "FR"
            else -> null
        }

        val sizeRegex = Regex("""(\d+(?:\.\d+)?)\s*(gb|mb|tb)""", RegexOption.IGNORE_CASE)
        val match = sizeRegex.find(raw)
        val sizeBytes = match?.let {
            val number = it.groupValues[1].toDoubleOrNull() ?: return@let null
            when (it.groupValues[2].lowercase()) {
                "tb" -> (number * 1024 * 1024 * 1024 * 1024).toLong()
                "gb" -> (number * 1024 * 1024 * 1024).toLong()
                "mb" -> (number * 1024 * 1024).toLong()
                else -> null
            }
        }

        return ParsedStreamMetadata(
            resolution = resolution,
            hdr = hdr,
            codec = codec,
            audio = audio,
            sizeBytes = sizeBytes,
            language = language,
            rdCached = "[rd+]" in text || " rd+ " in " $text ",
            rdDownload = "[rd download]" in text || "rd download" in text
        )
    }

    private fun normalizeManifestUrl(raw: String): String? {
        val value = raw.trim().trimEnd('/')
        if (!value.startsWith("https://") && !value.startsWith("http://")) return null
        return if (value.endsWith("/manifest.json")) value else "$value/manifest.json"
    }
}
