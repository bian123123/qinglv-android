package com.qinglv.health.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ThemeMode

@Immutable
data class QingLvPalette(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val sheetSurface: Color,
    val inputSurface: Color,
    val plumHeroStart: Color,
    val plumHeroMid: Color,
    val plumHeroEnd: Color,
    val emblemDark: Color,
    val limeAccent: Color,
    val limeTextOnDark: Color,
    val inkOnLime: Color,
    val violetPrimary: Color,
    val onVioletPrimary: Color,
    val violetSoft: Color,
    val mintSoft: Color,
    val mintInk: Color,
    val peachSoft: Color,
    val peachInk: Color,
    val skySoft: Color,
    val skyInk: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val dividerLight: Color,
    val cardHairline: Color,
    val glassCapsuleBg: Color,
    val heroSubtext: Color
)

private val LightQingLvPalette = QingLvPalette(
    isDark = false,
    background = Color(0xFFF7F7FB),
    cardSurface = Color(0xFFFFFFFF),
    sheetSurface = Color(0xFFFFFFFF),
    inputSurface = Color(0xFFF3F2F9),
    plumHeroStart = Color(0xFF2D2742),
    plumHeroMid = Color(0xFF3A3256),
    plumHeroEnd = Color(0xFF4A3F6D),
    emblemDark = Color(0xFF2B2640),
    limeAccent = Color(0xFFC8EE6D),
    limeTextOnDark = Color(0xFFC8EE6D),
    inkOnLime = Color(0xFF1E1B2E),
    violetPrimary = Color(0xFF7461F2),
    onVioletPrimary = Color(0xFFFFFFFF),
    violetSoft = Color(0xFFEFECFF),
    mintSoft = Color(0xFFEAF7DC),
    mintInk = Color(0xFF48731E),
    peachSoft = Color(0xFFFFF1E6),
    peachInk = Color(0xFFC96A29),
    skySoft = Color(0xFFE8F4FD),
    skyInk = Color(0xFF2B7BB9),
    inkPrimary = Color(0xFF1F1D2B),
    inkSecondary = Color(0xFF5D5B6E),
    inkMuted = Color(0xFF9391A3),
    dividerLight = Color(0xFFECEBF4),
    cardHairline = Color(0xFFEBE8F7),
    glassCapsuleBg = Color(0xDCFFFFFF),
    heroSubtext = Color(0xFFC5BED8)
)

private val DarkQingLvPalette = QingLvPalette(
    isDark = true,
    background = Color(0xFF13101D),
    cardSurface = Color(0xFF1D182B),
    sheetSurface = Color(0xFF1B1628),
    inputSurface = Color(0xFF27213A),
    plumHeroStart = Color(0xFF272140),
    plumHeroMid = Color(0xFF332B52),
    plumHeroEnd = Color(0xFF43376B),
    emblemDark = Color(0xFF2E2747),
    limeAccent = Color(0xFFC8EE6D),
    limeTextOnDark = Color(0xFFC8EE6D),
    inkOnLime = Color(0xFF1A1728),
    violetPrimary = Color(0xFF9E8CFF),
    onVioletPrimary = Color(0xFF14111F),
    violetSoft = Color(0xFF2D264A),
    mintSoft = Color(0xFF1F2F21),
    mintInk = Color(0xFFA2DF78),
    peachSoft = Color(0xFF34241E),
    peachInk = Color(0xFFF4A26E),
    skySoft = Color(0xFF1C2B3B),
    skyInk = Color(0xFF7BC4FA),
    inkPrimary = Color(0xFFF3F1FC),
    inkSecondary = Color(0xFFBEB9D4),
    inkMuted = Color(0xFF837D9C),
    dividerLight = Color(0xFF2C2540),
    cardHairline = Color(0xFF2E2744),
    glassCapsuleBg = Color(0xDC211C33),
    heroSubtext = Color(0xFFC8C1DF)
)

val LocalQingLvPalette = staticCompositionLocalOf { LightQingLvPalette }

object QingLvColors {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.isDark
    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.background
    val CardSurface: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.cardSurface
    val SheetSurface: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.sheetSurface
    val InputSurface: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.inputSurface
    val PlumHeroStart: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.plumHeroStart
    val PlumHeroMid: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.plumHeroMid
    val PlumHeroEnd: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.plumHeroEnd
    val EmblemDark: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.emblemDark
    val LimeAccent: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.limeAccent
    val LimeTextOnDark: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.limeTextOnDark
    val InkOnLime: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.inkOnLime
    val VioletPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.violetPrimary
    val OnVioletPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.onVioletPrimary
    val VioletSoft: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.violetSoft
    val MintSoft: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.mintSoft
    val MintInk: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.mintInk
    val PeachSoft: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.peachSoft
    val PeachInk: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.peachInk
    val SkySoft: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.skySoft
    val SkyInk: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.skyInk
    val InkPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.inkPrimary
    val InkSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.inkSecondary
    val InkMuted: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.inkMuted
    val DividerLight: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.dividerLight
    val CardHairline: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.cardHairline
    val GlassCapsuleBg: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.glassCapsuleBg
    val HeroSubtext: Color
        @Composable @ReadOnlyComposable get() = LocalQingLvPalette.current.heroSubtext
}

@Composable
fun QingLvTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val palette = if (useDark) DarkQingLvPalette else LightQingLvPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.violetPrimary,
            onPrimary = Color(0xFF14111F),
            secondary = palette.limeAccent,
            onSecondary = palette.inkOnLime,
            background = palette.background,
            onBackground = palette.inkPrimary,
            surface = palette.cardSurface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.violetSoft,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.dividerLight
        )
    } else {
        lightColorScheme(
            primary = palette.violetPrimary,
            onPrimary = Color.White,
            secondary = palette.limeAccent,
            onSecondary = palette.inkOnLime,
            background = palette.background,
            onBackground = palette.inkPrimary,
            surface = palette.cardSurface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.violetSoft,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.dividerLight
        )
    }

    val typography = Typography(
        headlineLarge = TextStyle(
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        ),
        headlineMedium = TextStyle(
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        ),
        titleLarge = TextStyle(
            fontSize = 19.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        ),
        titleMedium = TextStyle(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkPrimary
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            color = palette.inkSecondary
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted
        )
    )

    CompositionLocalProvider(
        LocalQingLvPalette provides palette,
        com.qinglv.health.ui.components.LocalHapticsEnabled provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography
        ) {
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            CompositionLocalProvider(
                androidx.compose.material3.LocalRippleConfiguration provides null,
                content = content
            )
        }
    }
}
