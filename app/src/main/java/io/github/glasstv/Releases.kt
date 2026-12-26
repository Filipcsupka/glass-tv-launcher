package io.github.glasstv

import android.util.Log
import org.json.JSONArray
import org.json.JSONException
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
    val backdropLarge: String get() = "https://image.tmdb.org/t/p/original$backdrop"
    val backdropSmall: String get() = "https://image.tmdb.org/t/p/w780$backdrop"
}

object Releases {
    private const val TAG = "Glass"

    private data class Provider(val packageName: String, val name: String, val id: Int)

    private val providers = listOf(
        Provider("com.netflix.ninja", "Netflix", 8),
        Provider("com.disney.disneyplus", "Disney+", 337),
        Provider("com.wbd.stream", "HBO Max", 1899),
        Provider("com.amazon.amazonvideo.livingroom", "Prime Video", 119),
    )

    val enabled: Boolean get() = BuildConfig.TMDB_TOKEN.isNotBlank()

    fun available(installed: Set<String>): Set<String> =
        providers.map { it.packageName }.filterTo(HashSet()) { it in installed }

    fun fetch(installed: Set<String>): List<Release>? {
        if (!enabled) return null
        val wanted = providers.filter { it.packageName in installed }
        if (wanted.isEmpty()) return emptyList()
        val today = LocalDate.now()
        val perProvider = wanted.map { provider ->
            val shows = query(
                "tv",
                provider,
                "first_air_date.gte=${today.minusDays(30)}&first_air_date.lte=$today",
            )
            val movies = query(
                "movie",
                provider,
                "primary_release_date.gte=${today.minusDays(120)}&primary_release_date.lte=$today",
            )
            if (shows == null && movies == null) null else shows.orEmpty().take(2) + movies.orEmpty().take(1)
        }
        if (perProvider.all { it == null }) return null
        val lists = perProvider.filterNotNull()
        val longest = lists.maxOf { it.size }
        return (0 until longest).flatMap { index -> lists.mapNotNull { it.getOrNull(index) } }
            .distinctBy { it.id }
    }

    private fun query(kind: String, provider: Provider, dateFilter: String): List<Release>? {
        val url = "https://api.themoviedb.org/3/discover/$kind" +
            "?watch_region=SK&with_watch_providers=${provider.id}" +
            "&with_watch_monetization_types=flatrate&sort_by=popularity.desc" +
            "&language=en-US&page=1&$dateFilter"
        val body = get(url)
        if (body == null) {
            Log.w(TAG, "TMDB $kind request for ${provider.name} failed")
            return null
        }
        return try {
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
        } catch (error: JSONException) {
            Log.w(TAG, "TMDB $kind response for ${provider.name} is malformed", error)
            null
        }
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
                provider = providers.firstOrNull { it.packageName == item.getString("package") }?.name
                    ?: item.getString("provider"),
                packageName = item.getString("package"),
            )
        }
    }.getOrDefault(emptyList())
}
