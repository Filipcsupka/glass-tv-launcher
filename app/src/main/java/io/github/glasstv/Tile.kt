package io.github.glasstv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager

data class Tile(
    val key: String,
    val label: String,
    val component: ComponentName? = null,
    val inputId: String? = null,
    val port: String? = null,
) {
    val isInput: Boolean get() = inputId != null

    val isPlayStation: Boolean get() = isInput && label.contains("PlayStation", ignoreCase = true)

    fun intent(): Intent {
        val base = if (inputId != null) {
            Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(inputId))
        } else {
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setComponent(component)
        }
        return base.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
}

class Catalog(private val context: Context) {
    private val packages = context.packageManager

    fun load(): List<Tile> = inputs() + apps()

    private fun apps(): List<Tile> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        return packages.queryIntentActivities(query, 0)
            .asSequence()
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName }
            .map { info ->
                Tile(
                    key = "app:${info.packageName}",
                    label = info.loadLabel(packages).toString(),
                    component = ComponentName(info.packageName, info.name),
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun inputs(): List<Tile> {
        val manager = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        val all = runCatching { manager.tvInputList }.getOrDefault(emptyList())
            .filter { it.isPassthroughInput }
        return all
            .filter { it.parentId == null && it.type == TvInputInfo.TYPE_HDMI }
            .map { hardware ->
                val device = all.firstOrNull { it.parentId == hardware.id }
                Tile(
                    key = "input:${hardware.id}",
                    label = device?.let { labelOf(it) } ?: labelOf(hardware),
                    inputId = hardware.id,
                    port = if (device != null) labelOf(hardware) else null,
                )
            }
    }

    private fun labelOf(info: TvInputInfo): String =
        info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
            ?: info.loadLabel(context).toString()
}

object Defaults {
    private val streaming = listOf(
        "com.netflix.ninja",
        "com.disney.disneyplus",
        "com.wbd.stream",
        "com.amazon.amazonvideo.livingroom",
        "com.google.android.youtube.tv",
        "net.cme.voyo.sk.tvapp",
        "com.canal.android.canal",
        "com.spotify.tv.android",
        "com.google.android.youtube.tvmusic",
    )

    fun order(tiles: List<Tile>): List<String> {
        val available = tiles.map { it.key }.toSet()
        val consoles = tiles.filter { it.isPlayStation }.map { it.key }
        return consoles + streaming.map { "app:$it" }.filter { it in available }
    }
}
