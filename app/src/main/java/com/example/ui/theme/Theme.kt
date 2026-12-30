package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val IdgitalLightColorScheme = lightColorScheme(
    primary = IdgitalNavy,
    onPrimary = IdgitalWhite,
    primaryContainer = Color(0xFFE6ECF7),
    onPrimaryContainer = IdgitalNavy,
    secondary = Color(0xFF006D69),
    onSecondary = IdgitalWhite,
    secondaryContainer = SurfaceLightContainerHigh,
    onSecondaryContainer = IdgitalNavy,
    tertiary = VerifiedEmerald,
    onTertiary = IdgitalWhite,
    tertiaryContainer = VerifiedEmeraldBg,
    onTertiaryContainer = Color(0xFF064E3B),
    background = SurfaceLightBg,
    onBackground = IdgitalNavy,
    surface = SurfaceLightBg,
    onSurface = IdgitalNavy,
    surfaceVariant = SurfaceLightContainer,
    onSurfaceVariant = IdgitalSlate,
    outline = SurfaceLightOutline,
    outlineVariant = SurfaceLightOutlineSubtle,
    error = AlertCrimson,
    onError = IdgitalWhite,
    errorContainer = AlertCrimsonBg,
    onErrorContainer = AlertCrimsonDarkBg,
    surfaceContainerLowest = IdgitalWhite,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = SurfaceLightContainer,
    surfaceContainerHigh = SurfaceLightContainerHigh,
    surfaceContainerHighest = Color(0xFFDFE6F0),
)

private val IdgitalDarkColorScheme = darkColorScheme(
    primary = Color(0xFF27E4CB),
    onPrimary = IdgitalNavy,
    primaryContainer = Color(0xFF1D325A),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = IdgitalSlateMuted,
    onSecondary = IdgitalNavyDeep,
    secondaryContainer = SurfaceDarkContainerHigh,
    onSecondaryContainer = SurfaceDarkText,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = VerifiedEmeraldDarkBg,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = SurfaceDarkBg,
    onBackground = SurfaceDarkText,
    surface = SurfaceDarkBg,
    onSurface = SurfaceDarkText,
    surfaceVariant = SurfaceDarkContainer,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = SurfaceDarkOutline,
    outlineVariant = Color(0xFF1B2B4B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = AlertCrimsonDarkBg,
    onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = IdgitalNavyDeep,
    surfaceContainerLow = Color(0xFF0B1529),
    surfaceContainer = SurfaceDarkContainer,
    surfaceContainerHigh = SurfaceDarkContainerHigh,
    surfaceContainerHighest = Color(0xFF213358),
)

val IdgitalShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun IdgitalTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> IdgitalDarkColorScheme
        else -> IdgitalLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IdgitalTypography,
        shapes = IdgitalShapes,
        content = content
    )
}
