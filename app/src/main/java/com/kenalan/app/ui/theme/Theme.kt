package com.kenalan.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.ThemeMode

@Immutable
data class StatusColorToken(
    val dot: Color,
    val container: Color,
    val onContainer: Color
)

@Immutable
data class KenalanStatusPalette(
    val mint: StatusColorToken,
    val yellow: StatusColorToken,
    val grey: StatusColorToken,
    val red: StatusColorToken
) {
    fun forCode(code: ColorCode): StatusColorToken = when (code) {
        ColorCode.MINT -> mint
        ColorCode.YELLOW -> yellow
        ColorCode.GREY -> grey
        ColorCode.RED -> red
    }
}

private val LightStatusPalette = KenalanStatusPalette(
    mint = StatusColorToken(dot = MintDefault, container = MintSoft, onContainer = MintDeep),
    yellow = StatusColorToken(dot = SunnyDefault, container = SunnySoft, onContainer = SunnyDeep),
    grey = StatusColorToken(dot = SmokeDefault, container = SmokeSoft, onContainer = SmokeDeep),
    red = StatusColorToken(dot = BlushDefault, container = BlushSoft, onContainer = BlushDeep)
)

private val DarkStatusPalette = KenalanStatusPalette(
    mint = StatusColorToken(dot = MintDefault, container = MintDarkContainer, onContainer = MintDarkOnContainer),
    yellow = StatusColorToken(dot = SunnyDefault, container = SunnyDarkContainer, onContainer = SunnyDarkOnContainer),
    grey = StatusColorToken(dot = SmokeDefault, container = SmokeDarkContainer, onContainer = SmokeDarkOnContainer),
    red = StatusColorToken(dot = BlushDefault, container = BlushDarkContainer, onContainer = BlushDarkOnContainer)
)

val LocalKenalanStatusPalette = staticCompositionLocalOf { LightStatusPalette }

private val LightColorScheme = lightColorScheme(
    primary = Kenalan500,
    onPrimary = Color.White,
    primaryContainer = Kenalan100,
    onPrimaryContainer = Kenalan900,
    secondary = MintDefault,
    onSecondary = Color.White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = MintDeep,
    tertiary = BlushDefault,
    onTertiary = Color.White,
    tertiaryContainer = BlushSoft,
    onTertiaryContainer = BlushDeep,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Kenalan400,
    onPrimary = Color(0xFF1A103D),
    primaryContainer = Kenalan800,
    onPrimaryContainer = Kenalan100,
    secondary = MintDefault,
    onSecondary = Color(0xFF042F22),
    secondaryContainer = MintDarkContainer,
    onSecondaryContainer = MintDarkOnContainer,
    tertiary = BlushDefault,
    onTertiary = Color(0xFF3E0A19),
    tertiaryContainer = BlushDarkContainer,
    onTertiaryContainer = BlushDarkOnContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

object KenalanThemeTokens {
    val statusColors: KenalanStatusPalette
        @Composable get() = LocalKenalanStatusPalette.current
}

@Composable
fun KenalanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusPalette = if (darkTheme) DarkStatusPalette else LightStatusPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalKenalanStatusPalette provides statusPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KenalanTypography,
            content = content
        )
    }
}
