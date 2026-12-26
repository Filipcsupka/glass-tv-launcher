package io.github.glasstv

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityEvent

class HomeKeys : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private val checkStock = Runnable {
        if (rootInActiveWindow?.packageName?.toString() == HomeModel.STOCK_PACKAGE && !stockAllowed) openHome()
    }

    override fun onServiceConnected() {
        checkStock.run()
        main.postDelayed(checkStock, STARTUP_RECHECK_MS)
    }

    private var tvInputOnTop = false
    private var passHome = false

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        tvInputOnTop = event.packageName?.toString() == TV_PACKAGE
        if (event.className?.toString() == STOCK_HOME && !stockAllowed) openHome()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        main.removeCallbacks(checkStock)
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            KeyEvent.KEYCODE_HOME -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) passHome = tvInputOnTop
                if (passHome) {
                    stockAllowed = false
                    return false
                }
                if (released(event)) {
                    if (event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout()) {
                        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                    } else {
                        stockAllowed = false
                        openHome()
                    }
                }
            }
            NETFLIX_KEY -> {
                val netflix = packageManager.getLeanbackLaunchIntentForPackage(NETFLIX_PACKAGE) ?: return false
                if (released(event)) open(netflix)
            }
            else -> return false
        }
        return true
    }

    private fun released(event: KeyEvent) = event.action == KeyEvent.ACTION_UP && !event.isCanceled

    private fun openHome() {
        open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setClass(this, MainActivity::class.java))
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    companion object {
        @Volatile
        var stockAllowed = false

        private const val NETFLIX_KEY = 4062
        private const val NETFLIX_PACKAGE = "com.netflix.ninja"
        private const val TV_PACKAGE = "com.tcl.tv"
        private const val STARTUP_RECHECK_MS = 4000L
        private const val STOCK_HOME = "${HomeModel.STOCK_PACKAGE}.home.HomeActivity"
    }
}
