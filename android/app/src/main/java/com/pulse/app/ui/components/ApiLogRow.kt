package com.pulse.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pulse.app.domain.RequestLogEntry
import com.pulse.app.ui.theme.PulseColors

private fun statusText(status: Int): String = if (status == 0) "No reply" else "HTTP $status"

private fun statusColour(status: Int): Color = when (status) {
    in 200..299 -> PulseColors.Live
    in 400..499 -> PulseColors.Amber
    else -> PulseColors.Danger
}

@Composable
fun ApiLogRow(exchange: RequestLogEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PulseColors.SurfaceRaised)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${exchange.method} ${exchange.path}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = PulseColors.TextPrimary,
            )
            Text("${exchange.durationMs} ms", style = MaterialTheme.typography.bodySmall, color = PulseColors.TextMuted)
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(statusText(exchange.status), statusColour(exchange.status))
    }
}
