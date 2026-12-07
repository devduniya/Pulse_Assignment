package com.pulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.pulse.app.ui.theme.PulseColors

@Composable
fun AnimatedMoney(
    amount: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    colour: Color = PulseColors.TextPrimary,
) {
    val shown by animateIntAsState(
        targetValue = amount,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "money-count",
    )
    Text("₹$shown", style = style.copy(fontFeatureSettings = "tnum"), color = colour, modifier = modifier)
}
