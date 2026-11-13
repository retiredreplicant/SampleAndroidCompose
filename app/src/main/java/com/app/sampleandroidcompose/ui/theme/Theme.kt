package com.app.sampleandroidcompose.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/*
 * A Material 3 color scheme maps roles (primary, surface, onSurface, error…) to actual colors.
 * Components use roles, not specific colors: a Button uses `primary`, text on it uses `onPrimary`.
 * Swapping the scheme (light/dark/dynamic) recolors the whole app consistently.
 * Roles not set here keep Material's default colors.
 */
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

/**
 * The app's theme. Wrapping content in it (see MainActivity and the previews) makes the colors and
 * typography available to every composable inside, through MaterialTheme.colorScheme and
 * MaterialTheme.typography.
 *
 * That works through CompositionLocals: values provided by a parent composable that any
 * descendant can read without passing them down as parameters. LocalContext below is another one.
 */
@Composable
fun SampleAndroidComposeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+: the scheme is generated from the user's wallpaper
    // ("Material You"), so the app matches their device. Older versions use the fixed schemes above
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}