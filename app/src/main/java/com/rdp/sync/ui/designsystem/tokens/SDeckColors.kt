package com.rdp.sync.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class SDeckColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfacePressed: Color,
    val border: Color,
    val borderFocused: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val success: Color,
    val successTint: Color,
    val warning: Color,
    val warningTint: Color,
    val danger: Color,
    val dangerTint: Color,
)

val SDeckDark = SDeckColors(
    isDark = true,
    canvas = Color(0xFF000000),
    surface = Color(0xFF121214),
    surfaceElevated = Color(0xFF1A1A1E),
    surfacePressed = Color(0xFF222227),
    border = Color(0xFF242428),
    borderFocused = Color(0xFF52525B),
    textPrimary = Color(0xFFF4F4F5),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFF52525B),
    accentPrimary = Color(0xFFF4F4F5),
    onAccentPrimary = Color(0xFF09090B),
    success = Color(0xFF22C55E),
    successTint = Color(0xFF22C55E).copy(alpha = 0.14f),
    warning = Color(0xFFEAB308),
    warningTint = Color(0xFFEAB308).copy(alpha = 0.14f),
    danger = Color(0xFFEF4444),
    dangerTint = Color(0xFFEF4444).copy(alpha = 0.14f),
)

val SDeckLight = SDeckColors(
    isDark = false,
    canvas = Color(0xFFF5F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEBEBEF),
    surfacePressed = Color(0xFFE2E2E7),
    border = Color(0xFFE0E0E5),
    borderFocused = Color(0xFF71717A),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFFA1A1AA),
    accentPrimary = Color(0xFF18181B),
    onAccentPrimary = Color(0xFFFFFFFF),
    success = Color(0xFF16A34A),
    successTint = Color(0xFF16A34A).copy(alpha = 0.14f),
    warning = Color(0xFFCA8A04),
    warningTint = Color(0xFFCA8A04).copy(alpha = 0.14f),
    danger = Color(0xFFDC2626),
    dangerTint = Color(0xFFDC2626).copy(alpha = 0.14f),
)
