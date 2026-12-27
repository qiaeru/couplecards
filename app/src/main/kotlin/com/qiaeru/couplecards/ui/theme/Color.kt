package com.qiaeru.couplecards.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.ColorRes
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.PaletteChoice
import java.util.concurrent.ConcurrentHashMap

// Past these, some hues turn neon once they fill half the screen.
private const val LIGHT_CONTAINER_CHROMA = 38f
private const val DARK_CONTAINER_CHROMA = 56f

/** One hue of a palette; [tone] goes from 0 (black) to 100 (white). */
private class Hue(val hue: Float, val chroma: Float) {
  fun tone(tone: Int, maxChroma: Float = chroma) =
    Color(ColorUtils.M3HCTToColor(hue, minOf(chroma, maxChroma), tone.toFloat()))
}

/**
 * The hues a color scheme is built from. [primary] colors the Home pile and
 * [tertiary] the Outdoor one, so the two must stay far apart.
 */
private class Seeds(val primary: Hue, val secondary: Hue, val tertiary: Hue) {
  val neutral = Hue(primary.hue, 6f)
  val neutralVariant = Hue(primary.hue, 14f)
}

private val Error = Hue(25f, 84f)

private fun seeds(palette: PaletteChoice) = when (palette) {
  PaletteChoice.SUNSET -> Seeds(Hue(40f, 90f), Hue(25f, 26f), Hue(325f, 72f))
  PaletteChoice.LAGOON -> Seeds(Hue(210f, 56f), Hue(200f, 22f), Hue(32f, 80f))
  PaletteChoice.MEADOW -> Seeds(Hue(145f, 60f), Hue(130f, 22f), Hue(355f, 72f))
  PaletteChoice.COUPLECARDS, PaletteChoice.DYNAMIC -> Seeds(Hue(10f, 84f), Hue(5f, 26f), Hue(285f, 80f))
}

// Containers sit at tone 80 in the light theme, not Material's usual 90: they
// fill half the screen and should read as color, not as tinted white.
private fun Seeds.light() = lightColorScheme(
  primary = primary.tone(42),
  onPrimary = primary.tone(100),
  primaryContainer = primary.tone(82, LIGHT_CONTAINER_CHROMA),
  onPrimaryContainer = primary.tone(12),
  inversePrimary = primary.tone(80),
  secondary = secondary.tone(40),
  onSecondary = secondary.tone(100),
  secondaryContainer = secondary.tone(88),
  onSecondaryContainer = secondary.tone(12),
  tertiary = tertiary.tone(42),
  onTertiary = tertiary.tone(100),
  tertiaryContainer = tertiary.tone(82, LIGHT_CONTAINER_CHROMA),
  onTertiaryContainer = tertiary.tone(12),
  background = neutral.tone(97),
  onBackground = neutral.tone(10),
  surface = neutral.tone(97),
  onSurface = neutral.tone(10),
  surfaceVariant = neutralVariant.tone(90),
  onSurfaceVariant = neutralVariant.tone(30),
  surfaceTint = primary.tone(42),
  inverseSurface = neutral.tone(20),
  inverseOnSurface = neutral.tone(95),
  error = Error.tone(40),
  onError = Error.tone(100),
  errorContainer = Error.tone(90),
  onErrorContainer = Error.tone(12),
  outline = neutralVariant.tone(50),
  outlineVariant = neutralVariant.tone(80),
  surfaceBright = neutral.tone(98),
  surfaceDim = neutral.tone(87),
  surfaceContainerLowest = neutral.tone(100),
  surfaceContainerLow = neutral.tone(95),
  surfaceContainer = neutral.tone(93),
  surfaceContainerHigh = neutral.tone(91),
  surfaceContainerHighest = neutral.tone(89)
)

private fun Seeds.dark() = darkColorScheme(
  primary = primary.tone(75),
  onPrimary = primary.tone(12),
  primaryContainer = primary.tone(30, DARK_CONTAINER_CHROMA),
  onPrimaryContainer = primary.tone(92),
  inversePrimary = primary.tone(42),
  secondary = secondary.tone(80),
  onSecondary = secondary.tone(20),
  secondaryContainer = secondary.tone(30),
  onSecondaryContainer = secondary.tone(92),
  tertiary = tertiary.tone(75),
  onTertiary = tertiary.tone(12),
  tertiaryContainer = tertiary.tone(30, DARK_CONTAINER_CHROMA),
  onTertiaryContainer = tertiary.tone(92),
  background = neutral.tone(6),
  onBackground = neutral.tone(92),
  surface = neutral.tone(6),
  onSurface = neutral.tone(92),
  surfaceVariant = neutralVariant.tone(30),
  onSurfaceVariant = neutralVariant.tone(80),
  surfaceTint = primary.tone(75),
  inverseSurface = neutral.tone(90),
  inverseOnSurface = neutral.tone(20),
  error = Error.tone(80),
  onError = Error.tone(20),
  errorContainer = Error.tone(30),
  onErrorContainer = Error.tone(90),
  outline = neutralVariant.tone(60),
  outlineVariant = neutralVariant.tone(30),
  surfaceBright = neutral.tone(24),
  surfaceDim = neutral.tone(6),
  surfaceContainerLowest = neutral.tone(4),
  surfaceContainerLow = neutral.tone(10),
  surfaceContainer = neutral.tone(12),
  surfaceContainerHigh = neutral.tone(17),
  surfaceContainerHighest = neutral.tone(22)
)

/** Wallpaper colors arrived with Android 12. */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// Each scheme takes some forty color conversions, and Settings shows them all.
private val schemes = ConcurrentHashMap<Pair<PaletteChoice, Boolean>, ColorScheme>()

/** Builds the fixed schemes ahead, off the main thread. */
fun warmUpSchemes() {
  for (palette in PaletteChoice.entries - PaletteChoice.DYNAMIC) for (light in listOf(true, false)) fixedScheme(palette, light)
}

internal fun fixedScheme(palette: PaletteChoice, light: Boolean) =
  schemes.getOrPut(palette to light) { if (light) seeds(palette).light() else seeds(palette).dark() }

/** The scheme of [palette]. */
@SuppressLint("NewApi") // Guarded by supportsDynamicColor.
fun colorScheme(context: Context, palette: PaletteChoice, light: Boolean): ColorScheme = when {
  palette == PaletteChoice.DYNAMIC && supportsDynamicColor -> dynamicScheme(context, light)
  else -> fixedScheme(palette, light)
}

// Recent Android versions give the two containers unrelated tones, pale next to
// deep in the dark theme. The piles take theirs straight from the wallpaper
// palettes, at the tones of the built-in schemes.
@RequiresApi(Build.VERSION_CODES.S)
private fun dynamicScheme(context: Context, light: Boolean): ColorScheme {
  fun color(@ColorRes id: Int) = Color(context.getColor(id))
  return if (light) {
    dynamicLightColorScheme(context).copy(
      primary = color(android.R.color.system_accent1_600),
      onPrimary = color(android.R.color.system_accent1_0),
      primaryContainer = color(android.R.color.system_accent1_200),
      onPrimaryContainer = color(android.R.color.system_accent1_900),
      tertiary = color(android.R.color.system_accent3_600),
      onTertiary = color(android.R.color.system_accent3_0),
      tertiaryContainer = color(android.R.color.system_accent3_200),
      onTertiaryContainer = color(android.R.color.system_accent3_900)
    )
  } else {
    dynamicDarkColorScheme(context).copy(
      primary = color(android.R.color.system_accent1_200),
      onPrimary = color(android.R.color.system_accent1_900),
      primaryContainer = color(android.R.color.system_accent1_700),
      onPrimaryContainer = color(android.R.color.system_accent1_100),
      tertiary = color(android.R.color.system_accent3_200),
      onTertiary = color(android.R.color.system_accent3_900),
      tertiaryContainer = color(android.R.color.system_accent3_700),
      onTertiaryContainer = color(android.R.color.system_accent3_100)
    )
  }
}

/** The colors of a pile and of its cards. */
@Immutable
class PileColors(val container: Color, val onContainer: Color, val accent: Color, val onAccent: Color)

@Composable
@ReadOnlyComposable
fun pileColors(pile: Pile): PileColors = with(MaterialTheme.colorScheme) {
  when (pile) {
    Pile.HOME -> PileColors(primaryContainer, onPrimaryContainer, primary, onPrimary)
    Pile.OUTDOOR -> PileColors(tertiaryContainer, onTertiaryContainer, tertiary, onTertiary)
  }
}
