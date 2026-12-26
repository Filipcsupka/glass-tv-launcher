package io.github.glasstv

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.tv.TvContract.WatchNextPrograms
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object WatchNext {
    const val PERMISSION = "android.permission.READ_TV_LISTINGS"
    private const val PREFIX = "tv:"
    private const val PER_APP = 2
    private const val PREFS = "watch_next"
    private const val HIDDEN = "hidden"

    var items by mutableStateOf<List<Watched>>(emptyList())
        private set

    fun isTv(key: String): Boolean = key.startsWith(PREFIX)

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    fun read(context: Context): List<Watched> {
        if (!allowed(context)) return emptyList()
        val hidden = hidden(context)
        val labels = HashMap<String, String>()
        val rows = ArrayList<Watched>()
        val projection = arrayOf(
            WatchNextPrograms.COLUMN_BROWSABLE,
            WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
            WatchNextPrograms.COLUMN_PACKAGE_NAME,
            WatchNextPrograms.COLUMN_TITLE,
            WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER,
            WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER,
            WatchNextPrograms.COLUMN_EPISODE_TITLE,
            WatchNextPrograms.COLUMN_DURATION_MILLIS,
            WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS,
            WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
            WatchNextPrograms.COLUMN_POSTER_ART_URI,
            WatchNextPrograms.COLUMN_THUMBNAIL_URI,
            WatchNextPrograms.COLUMN_INTENT_URI,
        )
        try {
            context.contentResolver.query(WatchNextPrograms.CONTENT_URI, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.text(WatchNextPrograms.COLUMN_BROWSABLE) == "0") continue
                    if (cursor.number(WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE) == WatchNextPrograms.WATCH_NEXT_TYPE_WATCHLIST.toLong()) continue
                    val packageName = cursor.text(WatchNextPrograms.COLUMN_PACKAGE_NAME) ?: continue
                    val title = cursor.text(WatchNextPrograms.COLUMN_TITLE)?.takeIf { it.isNotBlank() } ?: continue
                    if (packageName == context.packageName) continue
                    val key = "$PREFIX$packageName|$title"
                    if (key in hidden) continue
                    rows += Watched(
                        key = key,
                        packageName = packageName,
                        app = labels.getOrPut(packageName) { label(context, packageName) },
                        title = title,
                        subtitle = episode(cursor, title),
                        position = cursor.number(WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS),
                        duration = cursor.number(WatchNextPrograms.COLUMN_DURATION_MILLIS),
                        updated = cursor.number(WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS),
                        art = picture(cursor.text(WatchNextPrograms.COLUMN_THUMBNAIL_URI))
                            ?: picture(cursor.text(WatchNextPrograms.COLUMN_POSTER_ART_URI)),
                        link = cursor.text(WatchNextPrograms.COLUMN_INTENT_URI),
                    )
                }
            }
        } catch (_: RuntimeException) {
            return emptyList()
        }
        val perApp = HashMap<String, Int>()
        val seen = HashSet<String>()
        return rows.sortedByDescending { it.updated }.filter { item ->
            val count = perApp[item.packageName] ?: 0
            if (count >= PER_APP || !seen.add(item.key)) return@filter false
            perApp[item.packageName] = count + 1
            true
        }
    }

    fun publish(rows: List<Watched>) {
        items = rows
    }

    fun hide(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(HIDDEN, hidden(context) + key).apply()
        items = items.filter { it.key != key }
    }

    fun intent(link: String, packageName: String): Intent? {
        val intent = try {
            if (link.startsWith("intent:")) {
                Intent.parseUri(link, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(link))
            }
        } catch (_: Exception) {
            return null
        }
        val component = intent.component
        if (component != null && component.packageName != packageName) return null
        intent.selector = null
        intent.setPackage(packageName)
        intent.flags = intent.flags and (
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            ).inv()
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun hidden(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(HIDDEN, null)?.toSet().orEmpty()

    private fun episode(cursor: Cursor, title: String): String {
        val season = cursor.text(WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER)
        val number = cursor.text(WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER)
        val episode = if (season != null && number != null) {
            "S$season E$number"
        } else {
            cursor.text(WatchNextPrograms.COLUMN_EPISODE_TITLE)
        }
        return episode?.takeIf { it.isNotBlank() && !title.contains(it) }.orEmpty()
    }

    private fun picture(uri: String?): String? {
        val scheme = uri?.let { Uri.parse(it).scheme?.lowercase() } ?: return null
        return uri.takeIf { scheme == "https" || scheme == "content" || scheme == "android.resource" }
    }

    private fun label(context: Context, packageName: String): String = runCatching {
        val packages = context.packageManager
        packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun Cursor.text(column: String): String? {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) null else getString(index)
    }

    private fun Cursor.number(column: String): Long {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) 0L else getLong(index)
    }
}
