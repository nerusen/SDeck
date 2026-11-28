package com.rdp.sync.ui.designsystem.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun MetricText(
    value: String,
    unit: String? = null,
    modifier: Modifier = Modifier,
    large: Boolean = true
) {
    val c = SDeckTheme.colors
    val main = if (large) SDeckType.metricLarge else SDeckType.metricMedium
    Text(
        text = buildAnnotatedString {
            append(value)
            if (unit != null) {
                withStyle(SpanStyle(fontSize = main.fontSize * 0.5f, color = c.textSecondary)) {
                    append(" ")
                    append(unit)
                }
            }
        },
        style = main.copy(color = c.textPrimary),
        maxLines = 1,
        modifier = modifier,
    )
}
