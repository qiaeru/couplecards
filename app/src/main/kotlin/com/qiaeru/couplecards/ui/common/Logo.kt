package com.qiaeru.couplecards.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import com.qiaeru.couplecards.R
import kotlin.math.roundToInt

/** The Couplecards mark and name. Decorative. */
@Composable
internal fun Logo(
  modifier: Modifier = Modifier,
  style: TextStyle,
  color: Color = MaterialTheme.colorScheme.primary
) {
  val size = style.fontSize
  Row(
    modifier = modifier.clearAndSetSemantics {},
    horizontalArrangement = Arrangement.spacedBy(size.asDp(0.3f))
  ) {
    // Placed from the baseline, so that the heart faces the letters. The tail of
    // the p must not count: going down to it makes the mark look like it fell.
    Icon(
      painterResource(R.drawable.ic_logo),
      contentDescription = null,
      modifier = Modifier
        .size(size.asDp(MARK_ABOVE + MARK_BELOW))
        .alignBy { (it.measuredHeight * MARK_ABOVE / (MARK_ABOVE + MARK_BELOW)).roundToInt() },
      tint = color
    )
    Text(stringResource(R.string.app_name), Modifier.alignByBaseline(), color = color, style = style, maxLines = 1)
  }
}

// How far the mark reaches above and below the baseline, in em.
private const val MARK_ABOVE = 0.86f
private const val MARK_BELOW = 0.10f

/** In dp from the sp size, so the mark grows with the system font scale. */
@Composable
private fun TextUnit.asDp(factor: Float) = with(LocalDensity.current) { toDp() * factor }
