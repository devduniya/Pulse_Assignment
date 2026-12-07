package com.pulse.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulse.app.ui.theme.PulseColors

@Composable
fun AppHeader(busy: Boolean, logCount: Int, onOpenLog: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Pulse",
            style = MaterialTheme.typography.headlineMedium,
            color = PulseColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(visible = busy, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp).padding(end = 4.dp),
                strokeWidth = 2.dp,
                color = PulseColors.Live,
            )
        }
        GhostButton(text = "API log · $logCount", onClick = onOpenLog)
    }
}
