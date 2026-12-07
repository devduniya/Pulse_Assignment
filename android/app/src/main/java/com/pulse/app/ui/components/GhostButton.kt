package com.pulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulse.app.ui.theme.PulseColors

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = ControlShape,
        border = BorderStroke(1.dp, PulseColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = PulseColors.TextPrimary),
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
