package com.pulse.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pulse.app.presentation.ToastMessage

@Composable
fun ApiToastHost(message: ToastMessage?, onDismiss: (Long) -> Unit, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = message,
        contentKey = { it?.id },
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 2 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 2 })
        },
        label = "toast",
        modifier = modifier,
    ) { current ->
        if (current != null) {
            ApiToast(message = current, onDismiss = { onDismiss(current.id) })
        }
    }
}
