package com.pulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pulse.app.presentation.ToastMessage
import com.pulse.app.ui.theme.PulseColors
import kotlinx.coroutines.delay

@Composable
fun ApiToast(message: ToastMessage, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val accent = if (message.ok) PulseColors.Live else PulseColors.Danger
    LaunchedEffect(message.id) {
        delay(if (message.ok) 3_000L else 5_000L)
        onDismiss()
    }
    Surface(
        onClick = onDismiss,
        modifier = modifier.fillMaxWidth(),
        shape = ControlShape,
        color = PulseColors.SurfaceRaised,
        contentColor = PulseColors.TextPrimary,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = PulseColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
