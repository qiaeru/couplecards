package com.qiaeru.couplecards.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.qiaeru.couplecards.R

/**
 * Google Sans Flex, one variable file for the whole app. [round] sets its
 * ROND axis, from square to fully rounded terminals, and [width] stretches it.
 */
@OptIn(ExperimentalTextApi::class)
private fun flex(round: Float, width: Float) = FontFamily(
  listOf(400, 500, 600, 700, 800, 900).map { weight ->
    Font(
      R.font.google_sans_flex,
      weight = FontWeight(weight),
      variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.width(width),
        FontVariation.Setting("ROND", round)
      )
    )
  }
)

private val Text = flex(round = 60f, width = 100f)
private val Display = flex(round = 100f, width = 112f)

private fun TextStyle.display(weight: Int) = copy(fontFamily = Display, fontWeight = FontWeight(weight))
private fun TextStyle.text(weight: Int) = copy(fontFamily = Text, fontWeight = FontWeight(weight))

private val Default = Typography()

val Typography = Default.run {
  Typography(
    displayLarge = displayLarge.display(700),
    displayMedium = displayMedium.display(700),
    displaySmall = displaySmall.display(700),
    headlineLarge = headlineLarge.display(700),
    headlineMedium = headlineMedium.display(700),
    headlineSmall = headlineSmall.display(700),
    titleLarge = titleLarge.display(600),
    titleMedium = titleMedium.text(600),
    titleSmall = titleSmall.text(600),
    bodyLarge = bodyLarge.text(400),
    bodyMedium = bodyMedium.text(400),
    bodySmall = bodySmall.text(400),
    labelLarge = labelLarge.text(600),
    labelMedium = labelMedium.text(600),
    labelSmall = labelSmall.text(600),
    displayLargeEmphasized = displayLargeEmphasized.display(900),
    displayMediumEmphasized = displayMediumEmphasized.display(900),
    displaySmallEmphasized = displaySmallEmphasized.display(900),
    headlineLargeEmphasized = headlineLargeEmphasized.display(900),
    headlineMediumEmphasized = headlineMediumEmphasized.display(900),
    headlineSmallEmphasized = headlineSmallEmphasized.display(900),
    titleLargeEmphasized = titleLargeEmphasized.display(800),
    titleMediumEmphasized = titleMediumEmphasized.text(700),
    titleSmallEmphasized = titleSmallEmphasized.text(700),
    bodyLargeEmphasized = bodyLargeEmphasized.text(600),
    bodyMediumEmphasized = bodyMediumEmphasized.text(600),
    bodySmallEmphasized = bodySmallEmphasized.text(600),
    labelLargeEmphasized = labelLargeEmphasized.text(700),
    labelMediumEmphasized = labelMediumEmphasized.text(700),
    labelSmallEmphasized = labelSmallEmphasized.text(700)
  )
}
