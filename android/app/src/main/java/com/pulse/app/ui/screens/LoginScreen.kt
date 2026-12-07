package com.pulse.app.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.pulse.app.presentation.PulseUiState
import com.pulse.app.presentation.PulseViewModel
import com.pulse.app.ui.components.ControlShape
import com.pulse.app.ui.components.GhostButton
import com.pulse.app.ui.components.PrimaryButton
import com.pulse.app.ui.components.PulseCard
import com.pulse.app.ui.components.RevealIn
import com.pulse.app.ui.components.ScreenColumn
import com.pulse.app.ui.components.StatusPill
import com.pulse.app.ui.theme.PulseColors

@Composable
fun LoginScreen(state: PulseUiState, vm: PulseViewModel) {
    val phoneValid = state.phone.startsWith("+") && state.phone.length >= 9
    ScreenColumn {
        Text("Sign in", style = MaterialTheme.typography.displaySmall, color = PulseColors.TextPrimary)
        Text(
            "We send a one-time code to your phone. In this dev build the code shows on screen.",
            style = MaterialTheme.typography.bodyLarge,
            color = PulseColors.TextMuted,
        )

        PulseCard {
            Text("Phone number", style = MaterialTheme.typography.labelLarge, color = PulseColors.TextMuted)
            OutlinedTextField(
                value = state.phone,
                onValueChange = vm::onPhoneChange,
                singleLine = true,
                enabled = !state.busy,
                shape = ControlShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(
                text = if (state.codeSent) "Resend code" else "Send code",
                onClick = vm::requestCode,
                enabled = !state.busy && phoneValid,
            )
        }

        RevealIn(visible = state.codeSent) {
            PulseCard {
                Text("Enter the code", style = MaterialTheme.typography.labelLarge, color = PulseColors.TextMuted)
                state.devCodeHint?.let { hint ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(text = "Dev code $hint", color = PulseColors.Amber)
                        Spacer(Modifier.weight(1f))
                        GhostButton(text = "Use it", onClick = { vm.onCodeChange(hint) }, enabled = !state.busy)
                    }
                }
                OutlinedTextField(
                    value = state.code,
                    onValueChange = vm::onCodeChange,
                    singleLine = true,
                    enabled = !state.busy,
                    shape = ControlShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = "Verify and continue",
                    onClick = vm::verifyCode,
                    enabled = !state.busy && state.code.length == 6,
                )
            }
        }
    }
}
