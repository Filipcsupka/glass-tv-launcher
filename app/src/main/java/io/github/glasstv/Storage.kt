package io.github.glasstv

import android.os.Environment
import android.os.StatFs

data class Storage(val free: Long, val total: Long) {
    val low: Boolean get() = total > 0 && free < total / 10

    companion object {
        fun read(): Storage? = try {
            val stat = StatFs(Environment.getDataDirectory().path)
            Storage(free = stat.availableBytes, total = stat.totalBytes)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
