package com.pulse.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulse.app.presentation.PulseUiState
import com.pulse.app.presentation.PulseViewModel
import com.pulse.app.ui.components.AnimatedMoney
import com.pulse.app.ui.components.ElapsedClock
import com.pulse.app.ui.components.OnAirRings
import com.pulse.app.ui.components.PrimaryButton
import com.pulse.app.ui.components.PulseCard
import com.pulse.app.ui.components.RevealIn
import com.pulse.app.ui.components.ScreenColumn
import com.pulse.app.ui.components.StatusPill
import com.pulse.app.ui.theme.PulseColors

@Composable
fun InCallScreen(state: PulseUiState, vm: PulseViewModel) {
    val call = state.call ?: return
    val live = !call.ended

    ScreenColumn(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(4.dp))
        OnAirRings(live = live, initial = call.listenerName.take(1))
        Text(call.listenerName, style = MaterialTheme.typography.headlineMedium, color = PulseColors.TextPrimary)
        StatusPill(
            text = if (live) "On air" else "Call ended",
            color = if (live) PulseColors.Live else PulseColors.TextMuted,
            pulsing = live,
        )

        PulseCard {
            Row {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Elapsed", style = MaterialTheme.typography.labelLarge, color = PulseColors.TextMuted)
                    ElapsedClock(seconds = state.callElapsedSeconds, style = MaterialTheme.typography.headlineLarge)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Balance (server)", style = MaterialTheme.typography.labelLarge, color = PulseColors.TextMuted)
                    AnimatedMoney(amount = call.balance, style = MaterialTheme.typography.headlineLarge)
                }
            }
            Text(
                "${call.billedMinutes} minute(s) billed · ₹${call.chargedTotal} charged",
                style = MaterialTheme.typography.bodySmall,
                color = PulseColors.TextMuted,
            )
        }

        AnimatedVisibility(visible = state.reconnecting && live, enter = fadeIn(), exit = fadeOut()) {
            StatusPill(text = "Reconnecting…", color = PulseColors.Amber)
        }

        AnimatedVisibility(
            visible = live,
            enter = fadeIn(tween(250)) + expandVertically(tween(250)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
        ) {
            PrimaryButton(text = "End call", onClick = vm::endCall, enabled = !state.busy, danger = true)
        }

        RevealIn(visible = !live) {
            PulseCard {
                Text(endedMessage(call.endReason), style = MaterialTheme.typography.titleMedium, color = PulseColors.TextPrimary)
                PrimaryButton(text = "Done", onClick = vm::dismissCall)
            }
        }
    }
}

private fun endedMessage(reason: String?): String = when (reason) {
    "balance_exhausted" -> "The wallet ran out at the end of the last paid minute."
    "disconnected" -> "Connection lost. You were billed up to the last heartbeat."
    else -> "Call ended."
}
