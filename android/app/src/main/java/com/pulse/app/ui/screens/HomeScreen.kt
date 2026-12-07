package com.pulse.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pulse.app.presentation.PulseUiState
import com.pulse.app.presentation.PulseViewModel
import com.pulse.app.ui.components.AnimatedMoney
import com.pulse.app.ui.components.ControlShape
import com.pulse.app.ui.components.GhostButton
import com.pulse.app.ui.components.ListenerCard
import com.pulse.app.ui.components.PrimaryButton
import com.pulse.app.ui.components.PulseCard
import com.pulse.app.ui.components.ScreenColumn
import com.pulse.app.ui.components.StaggeredIn
import com.pulse.app.ui.theme.PulseColors

@Composable
fun HomeScreen(state: PulseUiState, vm: PulseViewModel) {
    ScreenColumn {
        PulseCard {
            Text("Wallet balance", style = MaterialTheme.typography.labelLarge, color = PulseColors.TextMuted)
            Row(verticalAlignment = Alignment.Bottom) {
                val balance = state.balance
                if (balance != null) {
                    AnimatedMoney(amount = balance, style = MaterialTheme.typography.displayLarge)
                } else {
                    Text("…", style = MaterialTheme.typography.displayLarge, color = PulseColors.TextMuted)
                }
                Spacer(Modifier.weight(1f))
                GhostButton(text = "Refresh", onClick = vm::refreshHome, enabled = !state.busy)
            }
            Text(
                "Figures come from the server's ledger.",
                style = MaterialTheme.typography.bodySmall,
                color = PulseColors.TextMuted,
            )
        }

        PulseCard {
            Text("Add money", style = MaterialTheme.typography.titleMedium, color = PulseColors.TextPrimary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.topUpAmount,
                    onValueChange = vm::onTopUpAmountChange,
                    prefix = { Text("₹") },
                    singleLine = true,
                    enabled = !state.busy,
                    shape = ControlShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = "Top up",
                    onClick = vm::topUp,
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text("Listeners", style = MaterialTheme.typography.titleLarge, color = PulseColors.TextPrimary)
        if (state.listeners.isEmpty()) {
            Text("Loading listeners…", style = MaterialTheme.typography.bodyMedium, color = PulseColors.TextMuted)
        }
        state.listeners.forEachIndexed { index, listener ->
            StaggeredIn(index = index) {
                ListenerCard(listener = listener, enabled = !state.busy, onCall = { vm.startCall(listener) })
            }
        }
    }
}
