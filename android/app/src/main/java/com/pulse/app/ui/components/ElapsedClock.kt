package com.pulse.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

@Composable
fun ElapsedClock(seconds: Long, style: TextStyle, modifier: Modifier = Modifier) {
    Text(formatClock(seconds), style = style.copy(fontFeatureSettings = "tnum"), modifier = modifier)
}

private fun formatClock(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
