package com.qiaeru.couplecards.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.qiaeru.couplecards.state.PaletteChoice
import com.qiaeru.couplecards.state.ThemeMode
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.feedback.systemReducedMotion

/** Whether [mode] resolves to the light palette right now. */
@Composable
@ReadOnlyComposable
fun ThemeMode.isLight(): Boolean = when (this) {
  ThemeMode.DARK -> false
  ThemeMode.LIGHT -> true
  ThemeMode.SYSTEM -> !isSystemInDarkTheme()
}

@Composable
fun CouplecardsTheme(
  mode: ThemeMode = ThemeMode.SYSTEM,
  palette: PaletteChoice = PaletteChoice.COUPLECARDS,
  content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val light = mode.isLight()
  // The configuration changes with the wallpaper colors: read them again.
  val configuration = LocalConfiguration.current
  MaterialExpressiveTheme(
    colorScheme = remember(palette, light, configuration) { colorScheme(context, palette, light) },
    motionScheme = MotionScheme.expressive(),
    typography = Typography
  ) {
    CompositionLocalProvider(LocalReducedMotion provides systemReducedMotion(), content = content)
  }
}
