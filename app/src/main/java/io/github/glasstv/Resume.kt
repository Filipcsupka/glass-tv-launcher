package io.github.glasstv

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object Resume {
    fun liveSession(context: Context, item: Watched): MediaController? {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return null
        val sessions = runCatching {
            manager.getActiveSessions(ComponentName(context, MediaListener::class.java))
        }.getOrDefault(emptyList())
        return sessions.firstOrNull { controller ->
            controller.packageName == item.packageName && sameTitle(titleOf(controller), item.title)
        }
    }

    fun show(context: Context, controller: MediaController): Boolean {
        val activity = controller.sessionActivity ?: return false
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else {
            null
        }
        return runCatching { activity.send(context, 0, null, null, null, null, options) }.isSuccess
    }

    private fun titleOf(controller: MediaController): String? {
        val metadata = controller.metadata ?: return null
        return metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    }

    private fun sameTitle(a: String?, b: String?): Boolean =
        a != null && b != null && normalize(a) == normalize(b)

    fun normalize(value: String): String = value.replace(Regex("[\\s\\p{Z}]+"), " ").trim().lowercase()
}

object YouTubeLookup {
    const val PACKAGE = "com.google.android.youtube.tv"
    private const val ENDPOINT = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val CLIENT_VERSION = "2.20241126.01.00"
    private const val VIDEOS_ONLY = "EgIQAQ=="

    fun link(title: String, channel: String): String? {
        val body = JSONObject()
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", CLIENT_VERSION)
                        .put("hl", Locale.getDefault().toLanguageTag()),
                ),
            )
            .put("query", "$title $channel".trim())
            .put("params", VIDEOS_ONLY)
        val response = post(body.toString()) ?: return null
        val id = runCatching { find(JSONObject(response), title, channel) }.getOrNull() ?: return null
        return "https://www.youtube.com/watch?v=$id"
    }

    private fun find(node: Any?, title: String, channel: String): String? {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("videoRenderer")?.let { video ->
                    if (matches(video, title, channel)) return video.optString("videoId").takeIf { it.isNotBlank() }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    find(node.opt(keys.next()), title, channel)?.let { return it }
                }
            }
            is JSONArray -> for (index in 0 until node.length()) {
                find(node.opt(index), title, channel)?.let { return it }
            }
        }
        return null
    }

    private fun matches(video: JSONObject, title: String, channel: String): Boolean {
        val videoTitle = text(video.optJSONObject("title"))
        if (Resume.normalize(videoTitle) != Resume.normalize(title)) return false
        if (channel.isBlank()) return true
        return Resume.normalize(text(video.optJSONObject("ownerText"))) == Resume.normalize(channel)
    }

    private fun text(node: JSONObject?): String {
        if (node == null) return ""
        node.optString("simpleText").takeIf { it.isNotEmpty() }?.let { return it }
        val runs = node.optJSONArray("runs") ?: return ""
        return (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() }
    }

    private fun post(body: String): String? = runCatching {
        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        try {
            connection.outputStream.use { it.write(body.toByteArray()) }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
