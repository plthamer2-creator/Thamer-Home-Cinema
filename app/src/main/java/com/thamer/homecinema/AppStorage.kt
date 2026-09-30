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

    fun loadMyList(context: Context): List<StoredMedia> =
        readList(context, MY_LIST)

    fun saveMyList(context: Context, items: List<StoredMedia>) =
        writeList(context, MY_LIST, items)

    fun loadContinueWatching(context: Context): List<StoredMedia> =
        readList(context, CONTINUE)
            .sortedByDescending { it.updatedAt }

    fun upsertContinueWatching(context: Context, item: StoredMedia) {
        val current = loadContinueWatching(context).toMutableList()
        current.removeAll { sameMedia(it, item) }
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
            .orEmpty()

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
                            idPrefixes = jsonArrayToSet(o.optJSONArray("idPrefixes"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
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
                }
            )
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(ADDONS, arr.toString())
            .apply()
    }

    fun findContinueWatching(
        context: Context,
        tmdbId: Int?,
        mediaType: String,
        title: String
    ): StoredMedia? =
        loadContinueWatching(context).firstOrNull {
            if (tmdbId != null && it.tmdbId != null) {
                it.tmdbId == tmdbId && it.mediaType == mediaType
            } else {
                it.title == title && it.mediaType == mediaType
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

    private fun sameMedia(a: StoredMedia, b: StoredMedia): Boolean =
        if (a.tmdbId != null && b.tmdbId != null) {
            a.tmdbId == b.tmdbId && a.mediaType == b.mediaType
        } else {
            a.title == b.title && a.mediaType == b.mediaType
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
