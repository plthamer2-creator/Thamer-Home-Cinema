package com.thamer.homecinema

import android.content.Context
import android.net.Uri

/**
 * The addons that ship with the app. Each one can be opened on its own
 * configure page inside the app (to link Real-Debrid), and the ones that work
 * without configuration are installed automatically on first launch.
 *
 * All URLs were checked live on 2027-01-01.
 */
data class CatalogAddon(
    val key: String,
    val name: String,
    val description: String,
    val tags: List<String>,
    /** Manifest that works with no configuration, installed on first launch. */
    val defaultManifestUrl: String?,
    /** Page that lets the user link Real-Debrid and returns a personal manifest. */
    val configureUrl: String?,
    /** Text that identifies an installed copy of this addon (id or name). */
    val match: List<String>
)

object AddonCatalog {
    val addons: List<CatalogAddon> = listOf(
        CatalogAddon(
            key = "torrentio",
            name = "Torrentio",
            description = "Most used source addon. Best coverage of 4K / HDR / Dolby Vision with Real-Debrid.",
            tags = listOf("Sources", "Real-Debrid", "4K"),
            defaultManifestUrl = null,
            configureUrl = "https://torrentio.strem.fun/configure",
            match = listOf("torrentio")
        ),
        CatalogAddon(
            key = "comet",
            name = "Comet",
            description = "Fast debrid sources. Shows links already cached in your account first.",
            tags = listOf("Sources", "Real-Debrid"),
            defaultManifestUrl = null,
            configureUrl = "https://comet.elfhosted.com/configure",
            match = listOf("comet")
        ),
        CatalogAddon(
            key = "mediafusion",
            name = "MediaFusion",
            description = "Sources and catalogs, strong on regional and Arabic content.",
            tags = listOf("Sources", "Real-Debrid", "Arabic"),
            defaultManifestUrl = null,
            configureUrl = "https://mediafusion.elfhosted.com/configure",
            match = listOf("mediafusion", "media fusion")
        ),
        CatalogAddon(
            key = "aiostreams",
            name = "AIOStreams",
            description = "Combines several addons into one clean, sorted list.",
            tags = listOf("Aggregator", "Real-Debrid"),
            defaultManifestUrl = null,
            configureUrl = "https://aiostreams.elfhosted.com/stremio/configure",
            match = listOf("aiostreams")
        ),
        CatalogAddon(
            key = "stremthru-torz",
            name = "StremThru Torz",
            description = "Debrid-backed torrent search. A useful backup source.",
            tags = listOf("Sources", "Real-Debrid"),
            defaultManifestUrl = null,
            configureUrl = "https://stremthru.elfhosted.com/stremio/torz/configure",
            match = listOf("stremthru")
        ),
        CatalogAddon(
            key = "opensubtitles",
            name = "OpenSubtitles v3",
            description = "Official Stremio subtitles, all languages. Works without setup.",
            tags = listOf("Subtitles"),
            defaultManifestUrl = "https://opensubtitles-v3.strem.io/manifest.json",
            configureUrl = null,
            match = listOf("org.stremio.opensubtitlesv3", "opensubtitles")
        ),
        CatalogAddon(
            key = "submaker",
            name = "SubMaker",
            description = "Subtitles from SubDL, SubSource and more. Best source of Arabic subtitles.",
            tags = listOf("Subtitles", "Arabic"),
            defaultManifestUrl = null,
            configureUrl = "https://submaker.elfhosted.com/",
            match = listOf("submaker")
        )
    )

    fun installedCopy(entry: CatalogAddon, installed: List<InstalledAddon>): InstalledAddon? =
        installed.firstOrNull { addon ->
            val id = addon.id.lowercase()
            val name = addon.name.lowercase()
            entry.match.any { it in id || it in name }
        }

    /**
     * Torrentio's personal manifest is a documented URL pattern, so it can be
     * built directly from the Real-Debrid API key (no web page needed).
     */
    fun torrentioManifestFor(realDebridApiKey: String): String {
        val key = realDebridApiKey.trim()
        val options = "sort=qualitysize|debridoptions=nodownloadlinks|realdebrid=$key"
        return "https://torrentio.strem.fun/$options/manifest.json"
    }

    /** Asks Real-Debrid whether the API key is valid before building any addon URL. */
    suspend fun isValidRealDebridKey(key: String): Boolean =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val request = okhttp3.Request.Builder()
                    .url("https://api.real-debrid.com/rest/1.0/user")
                    .header("Authorization", "Bearer ${key.trim()}")
                    .build()
                okhttp3.OkHttpClient().newCall(request).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    /**
     * Turns any link an addon's configure page tries to open into an
     * https manifest URL, or null if it is not an install link.
     * Handles stremio://…/manifest.json and the web.stremio.com install link.
     */
    fun manifestFromInstallLink(link: String): String? {
        if (link.startsWith("stremio://")) {
            val manifest = link.replaceFirst("stremio://", "https://")
            return manifest.takeIf { it.contains("manifest.json") }
        }
        if (link.contains("web.stremio.com") || link.contains("app.strem.io")) {
            val addonParam = runCatching {
                val uri = Uri.parse(link.replace("/#/", "/"))
                uri.getQueryParameter("addon")
            }.getOrNull()
            if (!addonParam.isNullOrBlank() && addonParam.contains("manifest.json")) return addonParam
        }
        return null
    }

    private const val SEEDED_FLAG = "catalog_seeded_v1"

    /** Installs the addons that need no configuration, once. */
    suspend fun seedIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences("thamer_home_cinema", Context.MODE_PRIVATE)
        if (prefs.getBoolean(SEEDED_FLAG, false)) return

        var current = AppStorage.loadAddons(context)
        var allOk = true
        addons.forEach { entry ->
            val url = entry.defaultManifestUrl ?: return@forEach
            if (installedCopy(entry, current) != null) return@forEach
            val addon = AddonService.loadManifest(url)
            if (addon == null) {
                allOk = false
            } else {
                current = (current.filterNot { it.id == addon.id } + addon)
                    .sortedBy { it.name.lowercase() }
            }
        }
        AppStorage.saveAddons(context, current)
        if (allOk) prefs.edit().putBoolean(SEEDED_FLAG, true).apply()
    }
}
