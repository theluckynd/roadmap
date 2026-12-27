package com.theluckynd.roadmap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RoadmapColors {
    val Background = Color(0xFF0B0F17)
    val Surface = Color(0xFF131B2B)
    val SurfaceElevated = Color(0xFF192338)
    val GlassBorder = Color(0xFF28354D)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentCyanSoft = Color(0x2638BDF8)
    val AccentAmber = Color(0xFFFBBF24)
    val AccentAmberSoft = Color(0x24FBBF24)
    val AccentEmerald = Color(0xFF34D399)
    val AccentEmeraldSoft = Color(0x2434D399)
    val Danger = Color(0xFFF87171)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
    val ProgressTrack = Color(0xFF1E293B)
}

private val DarkColorScheme = darkColorScheme(
    primary = RoadmapColors.AccentCyan,
    onPrimary = Color(0xFF062030),
    secondary = RoadmapColors.AccentEmerald,
    onSecondary = Color(0xFF05291D),
    tertiary = RoadmapColors.AccentAmber,
    background = RoadmapColors.Background,
    onBackground = RoadmapColors.TextPrimary,
    surface = RoadmapColors.Surface,
    onSurface = RoadmapColors.TextPrimary,
    surfaceVariant = RoadmapColors.SurfaceElevated,
    onSurfaceVariant = RoadmapColors.TextMuted,
    outline = RoadmapColors.GlassBorder,
    error = RoadmapColors.Danger
)

private val RoadmapTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = RoadmapColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = RoadmapColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = RoadmapColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp
    )
)

@Composable
fun RoadmapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = RoadmapTypography,
        content = content
    )
}
