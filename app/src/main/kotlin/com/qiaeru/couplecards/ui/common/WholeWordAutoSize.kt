package com.qiaeru.couplecards.ui.common

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private const val ZERO_WIDTH_SPACE = '\u200B'

/** Lets a line end after a hyphen, which Android refuses when hyphenation is off. */
internal fun String.breakableAtHyphens(): String = replace("-", "-$ZERO_WIDTH_SPACE")

/**
 * The largest size, in sp, that fits without splitting a word between two lines.
 * The stock auto-size does not count a split word as overflow.
 */
internal data class WholeWordAutoSize(val min: Float, val max: Float) : TextAutoSize {
  override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
    var fitting: Float? = null
    var size = max
    while (size >= min) {
      val layout = performLayout(constraints, text, size.sp)
      if (!layout.overflows()) {
        if (!layout.splitsWord()) return size.sp
        if (fitting == null) fitting = size
      }
      size -= 0.5f
    }
    return (fitting ?: min).sp
  }
}

private fun TextLayoutResult.overflows() = hasVisualOverflow || isLineEllipsized(lineCount - 1)

private fun TextLayoutResult.splitsWord(): Boolean {
  val text = layoutInput.text
  return (0 until lineCount - 1).any { line ->
    val last = text[getLineEnd(line) - 1]
    !last.isWhitespace() && last != ZERO_WIDTH_SPACE
  }
}
