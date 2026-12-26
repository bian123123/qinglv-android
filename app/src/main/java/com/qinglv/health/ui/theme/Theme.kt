package com.qinglv.health.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object QingLvColors {
    val Background = Color(0xFFF7F7FB)
    val CardSurface = Color(0xFFFFFFFF)
    val PlumHeroStart = Color(0xFF2D2742)
    val PlumHeroMid = Color(0xFF3A3256)
    val PlumHeroEnd = Color(0xFF4A3F6D)
    val EmblemDark = Color(0xFF2B2640)

    val LimeAccent = Color(0xFFC8EE6D)
    val LimeAccentPressed = Color(0xFFB8E05A)
    val LimeTextOnDark = Color(0xFFC8EE6D)
    val InkOnLime = Color(0xFF1E1B2E)

    val VioletPrimary = Color(0xFF7461F2)
    val VioletSoft = Color(0xFFEFECFF)
    val MintSoft = Color(0xFFEAF7DC)
    val MintInk = Color(0xFF48731E)
    val PeachSoft = Color(0xFFFFF1E6)
    val PeachInk = Color(0xFFC96A29)
    val SkySoft = Color(0xFFE8F4FD)
    val SkyInk = Color(0xFF2B7BB9)

    val InkPrimary = Color(0xFF1F1D2B)
    val InkSecondary = Color(0xFF5D5B6E)
    val InkMuted = Color(0xFF9391A3)
    val DividerLight = Color(0xFFECEBF4)
    val CardHairline = Color(0xFFEBE8F7)
    val GlassCapsuleBg = Color(0xD9FFFFFF)
    val HeroSubtext = Color(0xFFC5BED8)
}

private val LightColors = lightColorScheme(
    primary = QingLvColors.VioletPrimary,
    onPrimary = Color.White,
    secondary = QingLvColors.LimeAccent,
    onSecondary = QingLvColors.InkOnLime,
    background = QingLvColors.Background,
    onBackground = QingLvColors.InkPrimary,
    surface = QingLvColors.CardSurface,
    onSurface = QingLvColors.InkPrimary,
    surfaceVariant = QingLvColors.VioletSoft,
    onSurfaceVariant = QingLvColors.InkSecondary,
    outline = QingLvColors.DividerLight
)

private val QingLvTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        color = QingLvColors.InkPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        color = QingLvColors.InkPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        color = QingLvColors.InkPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = QingLvColors.InkPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = QingLvColors.InkSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = QingLvColors.InkMuted
    )
)

@Composable
fun QingLvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = QingLvTypography,
        content = content
    )
}
