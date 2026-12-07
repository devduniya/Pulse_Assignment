package com.pulse.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pulse.app.domain.RequestLogEntry
import com.pulse.app.ui.theme.PulseColors

@Composable
fun ApiLogDialog(log: List<RequestLogEntry>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val entered = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = entered,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)),
        ) {
            Surface(
                shape = CardShape,
                color = PulseColors.Surface,
                border = BorderStroke(1.dp, PulseColors.Outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("API log", style = MaterialTheme.typography.headlineSmall, color = PulseColors.TextPrimary)
                    Text(
                        "Newest first. Status and timing only; responses are not shown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PulseColors.TextMuted,
                    )
                    if (log.isEmpty()) {
                        Text("No requests yet.", style = MaterialTheme.typography.bodyMedium, color = PulseColors.TextMuted)
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 440.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(log, key = { it.id }) { exchange ->
                                ApiLogRow(exchange = exchange)
                            }
                        }
                    }
                    GhostButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
