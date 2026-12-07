package com.pulse.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.app.ui.theme.PulseColors

@Composable
fun OnAirRings(live: Boolean, initial: String, modifier: Modifier = Modifier) {
    val colour = if (live) PulseColors.Live else PulseColors.TextMuted
    val wave = if (live) rippleWave() else 0f
    Box(modifier = modifier.size(230.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = size.minDimension / 2f
            val centre = Offset(size.width / 2f, size.height / 2f)
            if (live) {
                for (ring in 0 until 3) {
                    val phase = (wave + ring / 3f) % 1f
                    drawCircle(
                        color = colour.copy(alpha = (1f - phase) * 0.32f),
                        radius = maxRadius * (0.5f + 0.5f * phase),
                        center = centre,
                    )
                }
            }
            drawCircle(color = colour.copy(alpha = 0.12f), radius = maxRadius * 0.7f, center = centre)
            drawCircle(color = colour, radius = maxRadius * 0.52f, center = centre)
        }
        Text(
            text = initial.take(1).uppercase(),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            color = PulseColors.Ink,
        )
    }
}

@Composable
private fun rippleWave(): Float {
    val transition = rememberInfiniteTransition(label = "ripple")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple-wave",
    )
    return wave
}
