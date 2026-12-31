package com.thamer.homecinema

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class StoredMedia(
    val title: String,
    val meta: String,
    val badge: String,
    val year: String,
    val runtime: String,
    val rating: String,
    val genres: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val tmdbId: Int?,
    val mediaType: String,
    val imdbId: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val progressPercent: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L
)

object AppStorage {
    private const val PREFS = "thamer_home_cinema"
    private const val MY_LIST = "my_list"
    private const val CONTINUE = "continue_watching"
    private const val ADDONS = "installed_addons"
    private const val REAL_DEBRID_SESSION = "real_debrid_session"

    fun loadMyList(context: Context): List<StoredMedia> =
        readList(context, MY_LIST)

    fun saveMyList(context: Context, items: List<StoredMedia>) =
        writeList(context, MY_LIST, items)

    fun loadContinueWatching(context: Context): List<StoredMedia> {
        val sorted = readList(context, CONTINUE)
            .sortedByDescending { it.updatedAt }

        val seenSeries = mutableSetOf<String>()
        return sorted.filter { item ->
            if (item.mediaType != "tv") {
                true
            } else {
                val key = if (item.tmdbId != null) {
                    "tmdb:${item.tmdbId}"
                } else {
                    "title:${item.title.lowercase()}"
                }
                seenSeries.add(key)
            }
        }
    }

    fun upsertContinueWatching(context: Context, item: StoredMedia) {
        val current = readList(context, CONTINUE).toMutableList()

        if (item.mediaType == "tv") {
            current.removeAll { existing ->
                if (item.tmdbId != null && existing.tmdbId != null) {
                    existing.mediaType == "tv" && existing.tmdbId == item.tmdbId
                } else {
                    existing.mediaType == "tv" &&
                        existing.title.equals(item.title, ignoreCase = true)
                }
            }
        } else {
            current.removeAll { sameMedia(it, item) }
        }

        current.add(0, item.copy(updatedAt = System.currentTimeMillis()))
        writeList(context, CONTINUE, current.take(12))
    }

    fun removeContinueWatching(context: Context, item: StoredMedia) {
        val current = loadContinueWatching(context).filterNot { sameMedia(it, item) }
        writeList(context, CONTINUE, current)
    }

    fun clearContinueWatching(context: Context) {
        writeList(context, CONTINUE, emptyList())
    }

    fun loadAddons(context: Context): List<InstalledAddon> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(ADDONS, "[]")
            ?.let { SecureText.decrypt(it) }
            ?: "[]"

        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        InstalledAddon(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            version = o.optString("version"),
                            description = o.optString("description"),
                            manifestUrl = o.optString("manifestUrl"),
                            baseUrl = o.optString("baseUrl"),
                            resources = jsonArrayToSet(o.optJSONArray("resources")),
                            types = jsonArrayToSet(o.optJSONArray("types")),
                            idPrefixes = jsonArrayToSet(o.optJSONArray("idPrefixes")),
                            enabled = if (o.has("enabled")) o.optBoolean("enabled", true) else true,
                            priority = o.optInt("priority", 100)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun loadRealDebridSession(context: Context): RealDebridSession? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(REAL_DEBRID_SESSION, null)
            ?.let { SecureText.decrypt(it) }
            ?: return null

        return runCatching {
            val o = JSONObject(raw)
            RealDebridSession(
                clientId = o.getString("clientId"),
                clientSecret = o.getString("clientSecret"),
                accessToken = o.getString("accessToken"),
                refreshToken = o.getString("refreshToken"),
                expiresAtMs = o.optLong("expiresAtMs", 0L)
            )
        }.getOrNull()
    }

    fun saveRealDebridSession(context: Context, session: RealDebridSession?) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (session == null) {
            prefs.edit().remove(REAL_DEBRID_SESSION).apply()
            return
        }

        val json = JSONObject().apply {
            put("clientId", session.clientId)
            put("clientSecret", session.clientSecret)
            put("accessToken", session.accessToken)
            put("refreshToken", session.refreshToken)
            put("expiresAtMs", session.expiresAtMs)
        }
        prefs.edit().putString(REAL_DEBRID_SESSION, SecureText.encrypt(json.toString())).apply()
    }

    fun saveAddons(context: Context, addons: List<InstalledAddon>) {
        val arr = JSONArray()
        addons.forEach { addon ->
            arr.put(
                JSONObject().apply {
                    put("id", addon.id)
                    put("name", addon.name)
                    put("version", addon.version)
                    put("description", addon.description)
                    put("manifestUrl", addon.manifestUrl)
                    put("baseUrl", addon.baseUrl)
                    put("resources", setToJsonArray(addon.resources))
                    put("types", setToJsonArray(addon.types))
                    put("idPrefixes", setToJsonArray(addon.idPrefixes))
                    put("enabled", addon.enabled)
                    put("priority", addon.priority)
                }
            )
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(ADDONS, SecureText.encrypt(arr.toString()))
            .apply()
    }

    fun findContinueWatching(
        context: Context,
        tmdbId: Int?,
        mediaType: String,
        title: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ): StoredMedia? =
        loadContinueWatching(context).firstOrNull {
            val sameTitle = if (tmdbId != null && it.tmdbId != null) {
                it.tmdbId == tmdbId && it.mediaType == mediaType
            } else {
                it.title == title && it.mediaType == mediaType
            }

            if (mediaType == "tv" && seasonNumber != null && episodeNumber != null) {
                sameTitle &&
                    it.seasonNumber == seasonNumber &&
                    it.episodeNumber == episodeNumber
            } else {
                sameTitle
            }
        }

    private fun jsonArrayToSet(array: JSONArray?): Set<String> {
        if (array == null) return emptySet()
        return buildSet {
            for (i in 0 until array.length()) {
                array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }

    private fun setToJsonArray(values: Set<String>): JSONArray =
        JSONArray().apply {
            values.forEach { value -> put(value) }
        }

    private fun sameMedia(a: StoredMedia, b: StoredMedia): Boolean {
        val sameBase = if (a.tmdbId != null && b.tmdbId != null) {
            a.tmdbId == b.tmdbId && a.mediaType == b.mediaType
        } else {
            a.title == b.title && a.mediaType == b.mediaType
        }

        return if (a.mediaType == "tv" || b.mediaType == "tv") {
            sameBase &&
                a.seasonNumber == b.seasonNumber &&
                a.episodeNumber == b.episodeNumber
        } else {
            sameBase
        }
    }

    private fun readList(context: Context, key: String): List<StoredMedia> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, "[]")
            .orEmpty()

        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        StoredMedia(
                            title = o.optString("title"),
                            meta = o.optString("meta"),
                            badge = o.optString("badge"),
                            year = o.optString("year"),
                            runtime = o.optString("runtime"),
                            rating = o.optString("rating"),
                            genres = o.optString("genres"),
                            overview = o.optString("overview"),
                            posterUrl = o.optString("posterUrl").takeIf { it.isNotBlank() },
                            backdropUrl = o.optString("backdropUrl").takeIf { it.isNotBlank() },
                            tmdbId = if (o.has("tmdbId") && !o.isNull("tmdbId")) o.optInt("tmdbId") else null,
                            mediaType = o.optString("mediaType", "movie"),
                            imdbId = o.optString("imdbId").takeIf { it.isNotBlank() },
                            seasonNumber = if (o.has("seasonNumber") && !o.isNull("seasonNumber")) o.optInt("seasonNumber") else null,
                            episodeNumber = if (o.has("episodeNumber") && !o.isNull("episodeNumber")) o.optInt("episodeNumber") else null,
                            episodeTitle = o.optString("episodeTitle").takeIf { it.isNotBlank() },
                            progressPercent = o.optInt("progressPercent", 0),
                            positionMs = o.optLong("positionMs", 0L),
                            durationMs = o.optLong("durationMs", 0L),
                            updatedAt = o.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeList(context: Context, key: String, items: List<StoredMedia>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("meta", item.meta)
                    put("badge", item.badge)
                    put("year", item.year)
                    put("runtime", item.runtime)
                    put("rating", item.rating)
                    put("genres", item.genres)
                    put("overview", item.overview)
                    put("posterUrl", item.posterUrl)
                    put("backdropUrl", item.backdropUrl)
                    put("tmdbId", item.tmdbId)
                    put("mediaType", item.mediaType)
                    put("imdbId", item.imdbId)
                    put("seasonNumber", item.seasonNumber)
                    put("episodeNumber", item.episodeNumber)
                    put("episodeTitle", item.episodeTitle)
                    put("progressPercent", item.progressPercent)
                    put("positionMs", item.positionMs)
                    put("durationMs", item.durationMs)
                    put("updatedAt", item.updatedAt)
                }
            )
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key, arr.toString())
            .apply()
    }
}
