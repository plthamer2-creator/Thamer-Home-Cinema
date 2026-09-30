package com.thamer.homecinema

import android.content.Context
import org.json.JSONArray

object WatchHistoryStorage {
    private const val PREFS = "thamer_home_cinema"
    private const val KEY = "watched_episodes"

    private fun episodeKey(
        tmdbId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): String = "$tmdbId:$seasonNumber:$episodeNumber"

    fun markWatched(
        context: Context,
        tmdbId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ) {
        val current = loadRaw(context).toMutableSet()
        current.add(episodeKey(tmdbId, seasonNumber, episodeNumber))
        saveRaw(context, current)
    }

    fun isWatched(
        context: Context,
        tmdbId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Boolean =
        episodeKey(tmdbId, seasonNumber, episodeNumber) in loadRaw(context)

    fun watchedForSeries(
        context: Context,
        tmdbId: Int
    ): Set<Pair<Int, Int>> =
        loadRaw(context).mapNotNull { raw ->
            val parts = raw.split(":")
            if (parts.size != 3) return@mapNotNull null
            val series = parts[0].toIntOrNull() ?: return@mapNotNull null
            val season = parts[1].toIntOrNull() ?: return@mapNotNull null
            val episode = parts[2].toIntOrNull() ?: return@mapNotNull null
            if (series == tmdbId) season to episode else null
        }.toSet()

    private fun loadRaw(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]")
            .orEmpty()

        return runCatching {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun saveRaw(context: Context, values: Set<String>) {
        val array = JSONArray()
        values.sorted().forEach { array.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, array.toString())
            .apply()
    }
}
