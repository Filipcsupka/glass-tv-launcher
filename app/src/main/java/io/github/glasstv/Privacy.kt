package io.github.glasstv

import android.content.Context
import android.content.pm.PackageManager

val DEBLOAT_PACKAGES = listOf(
    "com.android.adservices.api",
    "com.android.federatedcompute.services",
    "com.android.ondevicepersonalization.services",
    "com.google.android.feedback",
    "com.google.android.play.games",
    "com.tcl.logkit",
    "com.tcl.dashboard",
    "com.tcl.waterfall.overseas",
    "com.tcl.channelplus",
    "com.tcl.ocean.instructions",
    "com.tcl.repairguide",
    "com.tcl.exhibit",
    "com.tcl.magiconnectfree",
    "com.tcl.esticker",
    "com.tcl.tv.tclhome_passive",
)

data class Privacy(val blocked: Int, val total: Int) {
    val active: Int get() = total - blocked
    val clean: Boolean get() = active == 0

    private enum class State { Enabled, Disabled, Missing }

    companion object {
        fun read(context: Context): Privacy? {
            val packages = context.packageManager
            val installed = DEBLOAT_PACKAGES.map { packages.state(it) }.filter { it != State.Missing }
            if (installed.isEmpty()) return null
            return Privacy(blocked = installed.count { it == State.Disabled }, total = installed.size)
        }

        private fun PackageManager.state(name: String): State = try {
            val enabled = when (getApplicationEnabledSetting(name)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                    getApplicationInfo(name, PackageManager.MATCH_DISABLED_COMPONENTS).enabled
                else -> false
            }
            if (enabled) State.Enabled else State.Disabled
        } catch (_: IllegalArgumentException) {
            State.Missing
        } catch (_: PackageManager.NameNotFoundException) {
            State.Missing
        }
    }
}
