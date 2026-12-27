package com.qiaeru.couplecards.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val FlagShape = RoundedCornerShape(4.dp)

/**
 * The flag of a language, drawn rather than shipped: emoji flags do not show
 * on every system, and five tiny vector flags cost nothing. English uses the
 * Union Jack. Decorative: the language name sits next to it.
 */
@Composable
internal fun Flag(code: String, modifier: Modifier = Modifier, width: Dp = 28.dp) {
  Canvas(
    modifier
      .width(width)
      .aspectRatio(4f / 3f)
      .clip(FlagShape)
      .border(1.dp, Color.White.copy(alpha = 0.25f), FlagShape)
      .clearAndSetSemantics {}
  ) {
    when (code) {
      "fr" -> verticalThirds(Color(0xFF0055A4), Color.White, Color(0xFFEF4135))
      "it" -> verticalThirds(Color(0xFF009246), Color.White, Color(0xFFCE2B37))
      "de" -> horizontalBands(Color.Black to 1f, Color(0xFFDD0000) to 1f, Color(0xFFFFCE00) to 1f)
      "es" -> horizontalBands(Color(0xFFAA151B) to 1f, Color(0xFFF1BF00) to 2f, Color(0xFFAA151B) to 1f)
      else -> unionJack()
    }
  }
}

private fun DrawScope.verticalThirds(a: Color, b: Color, c: Color) {
  val third = size.width / 3
  listOf(a, b, c).forEachIndexed { i, color ->
    drawRect(color, Offset(third * i, 0f), Size(third + 0.5f, size.height))
  }
}

private fun DrawScope.horizontalBands(vararg bands: Pair<Color, Float>) {
  val total = bands.sumOf { it.second.toDouble() }.toFloat()
  var top = 0f
  for ((color, weight) in bands) {
    val h = size.height * weight / total
    drawRect(color, Offset(0f, top), Size(size.width, h + 0.5f))
    top += h
  }
}

private fun DrawScope.unionJack() {
  val w = size.width
  val h = size.height
  drawRect(Color(0xFF012169))
  val red = Color(0xFFC8102E)
  // Diagonals: white saltire, thin red one inside it.
  drawLine(Color.White, Offset(0f, 0f), Offset(w, h), h / 5)
  drawLine(Color.White, Offset(w, 0f), Offset(0f, h), h / 5)
  drawLine(red, Offset(0f, 0f), Offset(w, h), h / 15)
  drawLine(red, Offset(w, 0f), Offset(0f, h), h / 15)
  // Upright cross: white, then red inside.
  drawRect(Color.White, Offset(w / 2 - h / 6, 0f), Size(h / 3, h))
  drawRect(Color.White, Offset(0f, h / 2 - h / 6), Size(w, h / 3))
  drawRect(red, Offset(w / 2 - h / 10, 0f), Size(h / 5, h))
  drawRect(red, Offset(0f, h / 2 - h / 10), Size(w, h / 5))
}
