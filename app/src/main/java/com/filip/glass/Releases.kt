package com.filip.glass

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

data class Release(
    val id: String,
    val title: String,
    val overview: String,
    val year: String,
    val kind: String,
    val backdrop: String,
    val provider: String,
    val packageName: String,
) {
    val backdropLarge: String get() = "https://image.tmdb.org/t/p/w1280$backdrop"
    val backdropSmall: String get() = "https://image.tmdb.org/t/p/w300$backdrop"
}

object Releases {
    private data class Provider(val packageName: String, val name: String, val id: Int)

    private val providers = listOf(
        Provider("com.netflix.ninja", "Netflix", 8),
        Provider("com.disney.disneyplus", "Disney+", 337),
        Provider("com.wbd.stream", "Max", 1899),
        Provider("com.amazon.amazonvideo.livingroom", "Prime Video", 119),
    )

    val enabled: Boolean get() = BuildConfig.TMDB_TOKEN.isNotBlank()

    fun fetch(installed: Set<String>): List<Release>? {
        if (!enabled) return null
        val today = LocalDate.now()
        val perProvider = providers.filter { it.packageName in installed }.map { provider ->
            val shows = query(
                "tv",
                provider,
                "air_date.gte=${today.minusDays(30)}",
            )?.take(2).orEmpty()
            val movies = query(
                "movie",
                provider,
                "primary_release_date.gte=${today.minusDays(120)}",
            )?.take(1).orEmpty()
            shows + movies
        }
        if (perProvider.all { it.isEmpty() }) return null
        val longest = perProvider.maxOf { it.size }
        return (0 until longest).flatMap { index -> perProvider.mapNotNull { it.getOrNull(index) } }
            .distinctBy { it.id }
    }

    private fun query(kind: String, provider: Provider, dateFilter: String): List<Release>? {
        val url = "https://api.themoviedb.org/3/discover/$kind" +
            "?watch_region=SK&with_watch_providers=${provider.id}" +
            "&with_watch_monetization_types=flatrate&sort_by=popularity.desc" +
            "&language=en-US&page=1&$dateFilter"
        val body = get(url) ?: return null
        return runCatching {
            val results = JSONObject(body).getJSONArray("results")
            (0 until results.length()).mapNotNull { index ->
                val item = results.getJSONObject(index)
                val backdrop = item.optString("backdrop_path").takeIf { it.startsWith("/") } ?: return@mapNotNull null
                val title = item.optString(if (kind == "tv") "name" else "title").takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                Release(
                    id = "$kind-${item.getInt("id")}",
                    title = title,
                    overview = item.optString("overview"),
                    year = item.optString(if (kind == "tv") "first_air_date" else "release_date").take(4),
                    kind = if (kind == "tv") "Series" else "Movie",
                    backdrop = backdrop,
                    provider = provider.name,
                    packageName = provider.packageName,
                )
            }
        }.getOrNull()
    }

    private fun get(url: String): String? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        connection.setRequestProperty("Authorization", "Bearer ${BuildConfig.TMDB_TOKEN}")
        connection.setRequestProperty("Accept", "application/json")
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun encode(releases: List<Release>): String = JSONArray(
        releases.map { release ->
            JSONObject()
                .put("id", release.id)
                .put("title", release.title)
                .put("overview", release.overview)
                .put("year", release.year)
                .put("kind", release.kind)
                .put("backdrop", release.backdrop)
                .put("provider", release.provider)
                .put("package", release.packageName)
        },
    ).toString()

    fun decode(json: String): List<Release> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Release(
                id = item.getString("id"),
                title = item.getString("title"),
                overview = item.optString("overview"),
                year = item.optString("year"),
                kind = item.optString("kind"),
                backdrop = item.getString("backdrop"),
                provider = item.getString("provider"),
                packageName = item.getString("package"),
            )
        }
    }.getOrDefault(emptyList())
}
