package com.pospulse.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

// ─── Colour Palette ───────────────────────────────────────────────────────────

object PulseColors {
    // Backgrounds
    val Void       = Color(0xFF080B14)
    val Obsidian   = Color(0xFF0D1117)
    val Slate800   = Color(0xFF161B27)
    val Slate700   = Color(0xFF1E2535)
    val Slate600   = Color(0xFF252D40)
    val Slate500   = Color(0xFF2E3A50)

    // Light mode surfaces
    val CloudWhite = Color(0xFFF8FAFC)
    val Pearl      = Color(0xFFF1F5F9)
    val Silver     = Color(0xFFE2E8F0)

    // Primary — Electric Indigo
    val Indigo300  = Color(0xFFA5B4FC)
    val Indigo400  = Color(0xFF818CF8)
    val Indigo500  = Color(0xFF6366F1)
    val Indigo600  = Color(0xFF4F46E5)
    val IndigoGlow = Color(0x206366F1)
    val IndigoBg   = Color(0x0F6366F1)

    // Cyan accent
    val Cyan400    = Color(0xFF22D3EE)
    val Cyan500    = Color(0xFF06B6D4)
    val CyanGlow   = Color(0x1506B6D4)

    // Success
    val Emerald400 = Color(0xFF34D399)
    val Emerald500 = Color(0xFF10B981)
    val EmeraldGlow= Color(0x1510B981)

    // Warning (low stock)
    val Amber400   = Color(0xFFFBBF24)
    val Amber500   = Color(0xFFF59E0B)
    val AmberGlow  = Color(0x20F59E0B)

    // Danger
    val Rose400    = Color(0xFFFB7185)
    val Rose500    = Color(0xFFF43F5E)
    val RoseGlow   = Color(0x20F43F5E)

    // Text
    val TextPrimary   = Color(0xFFEEF2FF)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted     = Color(0xFF64748B)

    // Glass
    val GlassBg     = Color(0x0FFFFFFF)
    val GlassBorder = Color(0x14FFFFFF)

    // Category palette
    val CatPurple = Color(0xFF7C3AED)
    val CatBlue   = Color(0xFF2563EB)
    val CatCyan   = Color(0xFF0891B2)
    val CatGreen  = Color(0xFF059669)
    val CatYellow = Color(0xFFD97706)
    val CatOrange = Color(0xFFEA580C)
    val CatRose   = Color(0xFFBE185D)
}

// ─── Dark & Light Schemes ─────────────────────────────────────────────────────

val DarkColorScheme = darkColorScheme(
    primary          = PulseColors.Indigo500,
    onPrimary        = Color.White,
    primaryContainer = PulseColors.Indigo600,
    onPrimaryContainer = PulseColors.Indigo300,
    secondary        = PulseColors.Cyan500,
    onSecondary      = Color.White,
    tertiary         = PulseColors.Emerald500,
    onTertiary       = Color.White,
    background       = PulseColors.Void,
    onBackground     = PulseColors.TextPrimary,
    surface          = PulseColors.Obsidian,
    onSurface        = PulseColors.TextPrimary,
    surfaceVariant   = PulseColors.Slate700,
    onSurfaceVariant = PulseColors.TextSecondary,
    surfaceContainer = PulseColors.Slate800,
    outline          = PulseColors.Slate600,
    outlineVariant   = PulseColors.Slate500,
    error            = PulseColors.Rose500,
    onError          = Color.White,
    errorContainer   = PulseColors.RoseGlow,
    scrim            = Color(0xCC000000)
)

val LightColorScheme = lightColorScheme(
    primary          = PulseColors.Indigo600,
    onPrimary        = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = PulseColors.Indigo600,
    secondary        = PulseColors.Cyan500,
    onSecondary      = Color.White,
    background       = PulseColors.CloudWhite,
    onBackground     = Color(0xFF0F172A),
    surface          = Color.White,
    onSurface        = Color(0xFF0F172A),
    surfaceVariant   = PulseColors.Pearl,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainer = PulseColors.Silver,
    outline          = PulseColors.Silver,
    error            = PulseColors.Rose500,
    onError          = Color.White
)

// ─── Typography ───────────────────────────────────────────────────────────────

val PulseTypography = Typography(
    displayLarge = TextStyle(
        fontWeight    = FontWeight.Black,
        fontSize      = 52.sp,
        lineHeight    = 60.sp,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontWeight    = FontWeight.ExtraBold,
        fontSize      = 40.sp,
        lineHeight    = 48.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineLarge = TextStyle(
        fontWeight    = FontWeight.Bold,
        fontSize      = 28.sp,
        lineHeight    = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 22.sp,
        lineHeight    = 30.sp
    ),
    headlineSmall = TextStyle(
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 18.sp,
        lineHeight    = 26.sp
    ),
    titleLarge = TextStyle(
        fontWeight    = FontWeight.Medium,
        fontSize      = 16.sp,
        lineHeight    = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 14.sp,
        lineHeight    = 20.sp
    ),
    titleSmall = TextStyle(
        fontWeight    = FontWeight.Medium,
        fontSize      = 12.sp,
        lineHeight    = 18.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize   = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize   = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize   = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 14.sp,
        lineHeight    = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight    = FontWeight.Medium,
        fontSize      = 12.sp,
        lineHeight    = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontWeight    = FontWeight.Medium,
        fontSize      = 10.sp,
        lineHeight    = 14.sp,
        letterSpacing = 0.5.sp
    )
)

// ─── Spacing & Radius tokens ──────────────────────────────────────────────────

object Sp {
    val xs   = 4.dp
    val sm   = 8.dp
    val md   = 12.dp
    val lg   = 16.dp
    val xl   = 24.dp
    val xxl  = 32.dp
    val xxxl = 48.dp
}

object Rd {
    val sm   = 8.dp
    val md   = 12.dp
    val lg   = 16.dp
    val xl   = 20.dp
    val xxl  = 28.dp
    val full = 999.dp
}

// ─── Theme composable ─────────────────────────────────────────────────────────

@Composable
fun PosPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content  : @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography  = PulseTypography,
        content     = content
    )
}
