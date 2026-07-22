package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = RosePrimaryDark,
    onPrimary = RoseOnPrimaryDark,
    secondary = RoseSecondaryDark,
    onSecondary = RoseOnSecondaryDark,
    tertiary = RoseTertiaryDark,
    onTertiary = RoseOnTertiaryDark,
    background = RoseBackgroundDark,
    surface = RoseSurfaceDark,
    onBackground = RoseOnBackgroundDark,
    onSurface = RoseOnSurfaceDark
  )

private val LightColorScheme =
  lightColorScheme(
    primary = RosePrimaryLight,
    onPrimary = RoseOnPrimaryLight,
    secondary = RoseSecondaryLight,
    onSecondary = RoseOnSecondaryLight,
    tertiary = RoseTertiaryLight,
    onTertiary = RoseOnTertiaryLight,
    background = RoseBackgroundLight,
    surface = RoseSurfaceLight,
    onBackground = RoseOnBackgroundLight,
    onSurface = RoseOnSurfaceLight
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false, // Set to false to preserve our custom warm theme colors consistently
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
