package com.pulse.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun StaggeredIn(index: Int, content: @Composable () -> Unit) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    val delay = index * 90
    AnimatedVisibility(
        visibleState = shown,
        enter = fadeIn(tween(350, delayMillis = delay)) +
            slideInVertically(tween(350, delayMillis = delay)) { it / 6 },
    ) {
        content()
    }
}
