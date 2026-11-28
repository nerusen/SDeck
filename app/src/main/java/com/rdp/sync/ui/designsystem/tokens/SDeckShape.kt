package com.rdp.sync.ui.designsystem.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object SDeckShape {
    val controlRadius = 12.dp
    val control = RoundedCornerShape(controlRadius)
    val card = RoundedCornerShape(16.dp)
    val panel = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val pill = CircleShape
    val hairline = 1.dp
    val focus = 1.5.dp
}

object SDeckSpace {
    val s4 = 4.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s24 = 24.dp
    val s32 = 32.dp
    val s40 = 40.dp
    val s48 = 48.dp
    val s56 = 56.dp
}
