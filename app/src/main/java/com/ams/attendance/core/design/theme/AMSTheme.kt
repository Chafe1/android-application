package com.ams.attendance.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ams.attendance.core.design.colors.AMSColors
import com.ams.attendance.core.design.typography.AMSTypography

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class AMSExtendedColors(
    val navyHeader: Color,
    val onNavyHeader: Color,
    val navyMutedText: Color,
    val cardBorder: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val isDark: Boolean
)

val LocalAMSColors = staticCompositionLocalOf {
    AMSExtendedColors(
        navyHeader = AMSColors.DeepNavy,
        onNavyHeader = Color.White,
        navyMutedText = Color(0xFFB3C7EC),
        cardBorder = AMSColors.LightBorder,
        success = AMSColors.Success,
        successContainer = AMSColors.SuccessContainerLight,
        onSuccessContainer = AMSColors.OnSuccessContainerLight,
        warning = AMSColors.Warning,
        warningContainer = AMSColors.WarningContainerLight,
        onWarningContainer = AMSColors.OnWarningContainerLight,
        danger = AMSColors.Error,
        dangerContainer = AMSColors.ErrorContainerLight,
        onDangerContainer = AMSColors.OnErrorContainerLight,
        info = AMSColors.Info,
        infoContainer = AMSColors.InfoContainerLight,
        onInfoContainer = AMSColors.OnInfoContainerLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = AMSColors.RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = AMSColors.SkyBlueTint,
    onPrimaryContainer = AMSColors.DeepNavy,
    secondary = AMSColors.DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = AMSColors.SoftBlueWash,
    onSecondaryContainer = AMSColors.DeepNavy,
    tertiary = AMSColors.TealAccent,
    onTertiary = Color.White,
    background = AMSColors.LightBackground,
    onBackground = AMSColors.LightTextPrimary,
    surface = AMSColors.LightSurface,
    onSurface = AMSColors.LightTextPrimary,
    surfaceVariant = AMSColors.LightSurfaceVariant,
    onSurfaceVariant = AMSColors.LightTextSecondary,
    outline = AMSColors.LightBorder,
    outlineVariant = Color(0xFFE7EDF6),
    error = AMSColors.Error,
    onError = Color.White,
    errorContainer = AMSColors.ErrorContainerLight,
    onErrorContainer = AMSColors.OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = AMSColors.LuminousBlue,
    onPrimary = AMSColors.MidnightNavy,
    primaryContainer = Color(0xFF17315E),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF8AB4FF),
    onSecondary = AMSColors.MidnightNavy,
    secondaryContainer = AMSColors.NavyElevated,
    onSecondaryContainer = AMSColors.DarkTextPrimary,
    tertiary = Color(0xFF2DD4BF),
    onTertiary = AMSColors.MidnightNavy,
    background = AMSColors.MidnightNavy,
    onBackground = AMSColors.DarkTextPrimary,
    surface = AMSColors.NavySurface,
    onSurface = AMSColors.DarkTextPrimary,
    surfaceVariant = AMSColors.NavyElevated,
    onSurfaceVariant = AMSColors.DarkTextSecondary,
    outline = AMSColors.NavyBorder,
    outlineVariant = Color(0xFF1B2C4A),
    error = Color(0xFFFF6B61),
    onError = Color(0xFF2B0604),
    errorContainer = AMSColors.ErrorContainerDark,
    onErrorContainer = AMSColors.OnErrorContainerDark
)

private val AMSShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AMSTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val extended = if (isDark) {
        AMSExtendedColors(
            navyHeader = Color(0xFF0A1730),
            onNavyHeader = AMSColors.DarkTextPrimary,
            navyMutedText = Color(0xFF9EB4DB),
            cardBorder = AMSColors.NavyBorder,
            success = Color(0xFF32D583),
            successContainer = AMSColors.SuccessContainerDark,
            onSuccessContainer = AMSColors.OnSuccessContainerDark,
            warning = Color(0xFFFDB022),
            warningContainer = AMSColors.WarningContainerDark,
            onWarningContainer = AMSColors.OnWarningContainerDark,
            danger = Color(0xFFF97066),
            dangerContainer = AMSColors.ErrorContainerDark,
            onDangerContainer = AMSColors.OnErrorContainerDark,
            info = Color(0xFF53B1FD),
            infoContainer = AMSColors.InfoContainerDark,
            onInfoContainer = AMSColors.OnInfoContainerDark,
            isDark = true
        )
    } else {
        AMSExtendedColors(
            navyHeader = AMSColors.DeepNavy,
            onNavyHeader = Color.White,
            navyMutedText = Color(0xFFB3C7EC),
            cardBorder = AMSColors.LightBorder,
            success = AMSColors.Success,
            successContainer = AMSColors.SuccessContainerLight,
            onSuccessContainer = AMSColors.OnSuccessContainerLight,
            warning = AMSColors.Warning,
            warningContainer = AMSColors.WarningContainerLight,
            onWarningContainer = AMSColors.OnWarningContainerLight,
            danger = AMSColors.Error,
            dangerContainer = AMSColors.ErrorContainerLight,
            onDangerContainer = AMSColors.OnErrorContainerLight,
            info = AMSColors.Info,
            infoContainer = AMSColors.InfoContainerLight,
            onInfoContainer = AMSColors.OnInfoContainerLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalAMSColors provides extended) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
            typography = AMSTypography,
            shapes = AMSShapes,
            content = content
        )
    }
}

object AMSThemeDefaults {
    val colors: AMSExtendedColors
        @Composable get() = LocalAMSColors.current
}
