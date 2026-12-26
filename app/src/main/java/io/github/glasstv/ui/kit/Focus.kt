package io.github.glasstv.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.launch

@Stable
class FocusProgress {
    internal val animatable = Animatable(0f)
    internal var focused = false
    internal var armed = false
    internal var held = false
    val value: Float get() = animatable.value
}

private const val LONG_PRESS_MILLIS = 450L

@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onFocus: (() -> Unit)? = null,
    content: @Composable BoxScope.(FocusProgress) -> Unit,
) {
    val progress = remember { FocusProgress() }
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    val focus by rememberUpdatedState(onFocus)
    Box(
        modifier
            .onFocusChanged { state ->
                if (state.isFocused == progress.focused) return@onFocusChanged
                progress.focused = state.isFocused
                progress.armed = false
                if (state.isFocused) focus?.invoke()
                scope.launch {
                    progress.animatable.animateTo(
                        if (state.isFocused) 1f else 0f,
                        tween(if (state.isFocused) 140 else 110, easing = FastOutSlowInEasing),
                    )
                }
            }
            .focusable()
            .onKeyEvent { event ->
                if (event.key != Key.DirectionCenter && event.key != Key.Enter && event.key != Key.NumPadEnter) {
                    return@onKeyEvent false
                }
                val native = event.nativeKeyEvent
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        if (native.repeatCount == 0) {
                            progress.armed = true
                            progress.held = false
                        } else if (progress.armed && !progress.held && longClick != null) {
                            if (native.isLongPress || native.eventTime - native.downTime >= LONG_PRESS_MILLIS) {
                                progress.held = true
                                longClick?.invoke()
                            }
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        val fire = progress.armed && !progress.held
                        progress.armed = false
                        if (fire) click()
                        true
                    }
                    else -> false
                }
            },
    ) {
        content(progress)
    }
}

fun Modifier.focusScale(progress: FocusProgress, scale: Float): Modifier =
    if (scale == 1f) {
        this
    } else {
        graphicsLayer {
            val amount = 1f + (scale - 1f) * progress.value
            scaleX = amount
            scaleY = amount
        }
    }

suspend fun requestFocusWhenReady(requester: () -> FocusRequester?): Boolean {
    repeat(40) {
        val target = requester()
        if (target != null && runCatching { target.requestFocus() }.getOrDefault(false)) return true
        withFrameNanos { }
    }
    return false
}
