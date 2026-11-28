package com.rdp.sync.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class GlowBlob(
    val color: Color,
    val alpha: Float,
    val anchorX: Float,
    val anchorY: Float,
    val driftX: Float,
    val driftY: Float,
    val radius: Float,
    val periodMs: Int,
    val phase: Float,
)

@Immutable
data class SDeckColors(
    val isDark: Boolean,
    val canvas: Color,
    val canvasAlt: Color,
    val glow: List<GlowBlob>,
    val glassFill: Color,
    val glassFillRaised: Color,
    val sheetFill: Color,
    val hairlineTop: Color,
    val hairlineBottom: Color,
    val highlight: Color,
    val hudScrim: Color,
    val accent: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val controlBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val SDeckDark = SDeckColors(
    isDark = true,
    canvas = Color(0xFF060A17),
    canvasAlt = Color(0xFF0D0F12),
    glow = listOf(
        GlowBlob(Color(0xFF2A62F0), 0.30f, 0.15f, 0.12f, 0.12f, 0.08f, 0.85f, 38_000, 0.0f),
        GlowBlob(Color(0xFF4B3FE0), 0.18f, 0.90f, 0.45f, 0.10f, 0.10f, 0.75f, 53_000, 2.1f),
        GlowBlob(Color(0xFF1FA7D6), 0.14f, 0.35f, 0.95f, 0.14f, 0.06f, 0.70f, 67_000, 4.2f),
    ),
    glassFill = Color(0xFF121A2E).copy(alpha = 0.62f),
    glassFillRaised = Color(0xFF1A2440).copy(alpha = 0.72f),
    sheetFill = Color(0xFF0F1526).copy(alpha = 0.94f),
    hairlineTop = Color.White.copy(alpha = 0.16f),
    hairlineBottom = Color.White.copy(alpha = 0.05f),
    highlight = Color.White.copy(alpha = 0.06f),
    hudScrim = Color(0xFF0B1020).copy(alpha = 0.80f),
    accent = Color(0xFF6CB4FF),
    accentSolid = Color(0xFF2A62F0),
    onAccentSolid = Color(0xFFFFFFFF),
    controlBorder = Color(0xFF7D899E),
    textPrimary = Color(0xFFEAF0FA),
    textSecondary = Color(0xFFA3AEC4),
    textTertiary = Color(0xFF7D899E),
    textDisabled = Color(0xFF4F5A6E),
    success = Color(0xFF3DD68C),
    warning = Color(0xFFF2B84B),
    danger = Color(0xFFFF6B7A),
)

val SDeckLight = SDeckColors(
    isDark = false,
    canvas = Color(0xFFEDF2FA),
    canvasAlt = Color(0xFFE3ECF9),
    glow = listOf(
        GlowBlob(Color(0xFF7FB2FF), 0.38f, 0.15f, 0.12f, 0.12f, 0.08f, 0.85f, 38_000, 0.0f),
        GlowBlob(Color(0xFFB4BEFF), 0.30f, 0.90f, 0.45f, 0.10f, 0.10f, 0.75f, 53_000, 2.1f),
        GlowBlob(Color(0xFF8FD8F2), 0.26f, 0.35f, 0.95f, 0.14f, 0.06f, 0.70f, 67_000, 4.2f),
    ),
    glassFill = Color.White.copy(alpha = 0.66f),
    glassFillRaised = Color.White.copy(alpha = 0.80f),
    sheetFill = Color(0xFFF7FAFF).copy(alpha = 0.96f),
    hairlineTop = Color.White.copy(alpha = 0.90f),
    hairlineBottom = Color(0xFF0B1B3A).copy(alpha = 0.10f),
    highlight = Color.White.copy(alpha = 0.50f),
    hudScrim = Color(0xFF0B1020).copy(alpha = 0.80f),
    accent = Color(0xFF0A67C8),
    accentSolid = Color(0xFF0B5FD1),
    onAccentSolid = Color(0xFFFFFFFF),
    controlBorder = Color(0xFF6B7686),
    textPrimary = Color(0xFF0F1724),
    textSecondary = Color(0xFF475467),
    textTertiary = Color(0xFF5C6879),
    textDisabled = Color(0xFF9AA4B2),
    success = Color(0xFF1E8E55),
    warning = Color(0xFF9A6700),
    danger = Color(0xFFC42B3B),
)
