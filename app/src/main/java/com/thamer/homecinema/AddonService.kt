package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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
    val idPrefixes: Set<String>
)

data class AddonStream(
    val addonName: String,
    val name: String,
    val title: String,
    val url: String
)

object AddonService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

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

        val addonType = if (mediaType == "tv") "series" else "movie"
        if (addon.types.isNotEmpty() && addonType !in addon.types) return@withContext emptyList()

        if (
            addon.idPrefixes.isNotEmpty() &&
            addon.idPrefixes.none { externalId.startsWith(it) }
        ) {
            return@withContext emptyList()
        }

        val encodedId = externalId
            .split(":")
            .joinToString(":") { part ->
                URLEncoder.encode(part, "UTF-8").replace("+", "%20")
            }
        val url = "${addon.baseUrl}/stream/$addonType/$encodedId.json"
        val request = Request.Builder()
            .url(url)
            .header("accept", "application/json")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val root = JSONObject(response.body?.string().orEmpty())
                val streams = root.optJSONArray("streams") ?: return@use emptyList()

                buildList {
                    for (i in 0 until streams.length()) {
                        val item = streams.optJSONObject(i) ?: continue
                        val directUrl = item.optString("url")
                            .takeIf { it.startsWith("https://") || it.startsWith("http://") }
                            ?: continue

                        add(
                            AddonStream(
                                addonName = addon.name,
                                name = item.optString("name").ifBlank { addon.name },
                                title = item.optString("title").ifBlank {
                                    item.optString("description").ifBlank { "Direct stream" }
                                },
                                url = directUrl
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeManifestUrl(raw: String): String? {
        val value = raw.trim().trimEnd('/')
        if (!value.startsWith("https://") && !value.startsWith("http://")) return null
        return if (value.endsWith("/manifest.json")) value else "$value/manifest.json"
    }
}
