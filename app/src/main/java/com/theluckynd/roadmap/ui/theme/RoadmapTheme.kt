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
    val Background = Color(0xFF000000)
    val CharcoalGlass = Color(0xE6111111)
    val ActiveFill = Color(0xFF111111)
    val UpcomingFill = Color(0xFF0A0A0A)
    val DoneFill = Color(0xFFFFFFFF)
    val DoneText = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val MutedBorder = Color(0xFF444444)
    val MutedText = Color(0xFF888888)
    val ProgressTrack = Color(0xFF222222)
}

private val MonochromeColorScheme = darkColorScheme(
    primary = RoadmapColors.White,
    onPrimary = RoadmapColors.DoneText,
    secondary = RoadmapColors.White,
    onSecondary = RoadmapColors.DoneText,
    tertiary = RoadmapColors.MutedText,
    background = RoadmapColors.Background,
    onBackground = RoadmapColors.White,
    surface = RoadmapColors.ActiveFill,
    onSurface = RoadmapColors.White,
    surfaceVariant = RoadmapColors.UpcomingFill,
    onSurfaceVariant = RoadmapColors.MutedText,
    outline = RoadmapColors.MutedBorder,
    error = RoadmapColors.White,
    onError = RoadmapColors.DoneText
)

private val RoadmapTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = RoadmapColors.White
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = RoadmapColors.White
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = RoadmapColors.MutedText
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun RoadmapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = RoadmapTypography,
        content = content
    )
}
