package com.pulse.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulse.app.domain.Listener
import com.pulse.app.ui.theme.PulseColors

@Composable
fun ListenerCard(listener: Listener, enabled: Boolean, onCall: () -> Unit) {
    PulseCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar(initial = listener.name.take(1), size = 52.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(listener.name, style = MaterialTheme.typography.titleLarge, color = PulseColors.TextPrimary)
                Text(
                    "₹1 per started minute",
                    style = MaterialTheme.typography.bodySmall,
                    color = PulseColors.TextMuted,
                )
            }
        }
        PrimaryButton(text = "Call ${listener.name}", onClick = onCall, enabled = enabled)
    }
}
