package com.qiaeru.couplecards.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.qiaeru.couplecards.state.PaletteChoice
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text of the app must reach 4.5:1 on its background (WCAG AA), in every built-in palette. */
class ContrastTest {

  private val pairs: Map<String, (ColorScheme) -> Pair<Color, Color>> = mapOf(
    "text on the screen" to { it.onSurface to it.surface },
    "secondary text on the screen" to { it.onSurfaceVariant to it.surface },
    "secondary text on a row" to { it.onSurfaceVariant to it.surfaceContainerHighest },
    "section title" to { it.primary to it.surface },
    "text button in a dialog" to { it.primary to it.surfaceContainerHigh },
    "primary button" to { it.onPrimary to it.primary },
    "Outdoor button" to { it.onTertiary to it.tertiary },
    "Home pile" to { it.onPrimaryContainer to it.primaryContainer },
    "Outdoor pile" to { it.onTertiaryContainer to it.tertiaryContainer },
    "ban button" to { it.error to it.surfaceContainerLowest },
    "error button" to { it.onError to it.error },
    "toast" to { it.inverseOnSurface to it.inverseSurface },
    "toast action" to { it.inversePrimary to it.inverseSurface }
  )

  @Test
  fun `texts stand out from their background in every palette`() {
    for (palette in PaletteChoice.entries - PaletteChoice.DYNAMIC) for (light in listOf(true, false)) {
      val scheme = fixedScheme(palette, light)
      for ((name, colors) in pairs) {
        val (text, background) = colors(scheme)
        val ratio = contrast(text, background)
        assertTrue("$name, $palette, light=$light: $ratio", ratio >= 4.5f)
      }
    }
  }

  private fun contrast(a: Color, b: Color): Float {
    val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
  }
}
