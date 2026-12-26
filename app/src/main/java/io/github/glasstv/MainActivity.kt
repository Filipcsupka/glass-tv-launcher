package io.github.glasstv

import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import io.github.glasstv.ui.home.HomeScreen
import io.github.glasstv.ui.kit.AppArts
import io.github.glasstv.ui.kit.HeroArt
import io.github.glasstv.ui.kit.LocalImages
import io.github.glasstv.ui.kit.RemoteImages

class MainActivity : ComponentActivity() {
    private lateinit var model: HomeModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = HomeModel(applicationContext)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = model.back()
            },
        )
        setContent { HomeScreen(model) }
        window.setBackgroundDrawable(null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        model.home()
    }

    override fun onResume() {
        super.onResume()
        model.resume()
    }

    override fun onPause() {
        model.pause()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            HeroArt.trim()
            RemoteImages.trim()
            LocalImages.trim()
            AppArts.trim()
        }
    }

    override fun onDestroy() {
        model.close()
        super.onDestroy()
    }
}
