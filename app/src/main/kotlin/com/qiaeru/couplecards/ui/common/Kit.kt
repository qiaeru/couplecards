package com.qiaeru.couplecards.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.ui.card.EmojiImage
import com.qiaeru.couplecards.ui.theme.iridescent

/** An icon of the app's own set. Decorative unless given a [label]. */
@Composable
internal fun AppIcon(@DrawableRes icon: Int, label: String? = null, size: Dp = 24.dp, tint: Color = LocalContentColor.current) {
  Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(size), tint = tint)
}

/** An emoji sitting on a Material shape. */
@Composable
internal fun EmojiBadge(slug: String, shape: Shape, color: Color, size: Dp, modifier: Modifier = Modifier) {
  Box(modifier.size(size).clip(shape).background(color), contentAlignment = Alignment.Center) {
    EmojiImage(slug, Modifier.fillMaxSize(0.58f))
  }
}

/** A small pill of text. */
@Composable
internal fun Tag(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
  TagRow(modifier.clip(CircleShape).background(container), content, text)
}

/** The pill of a rare card, over the same living film as the card. */
@Composable
internal fun RareTag(text: String, modifier: Modifier = Modifier) {
  val scheme = MaterialTheme.colorScheme
  Box(modifier.clip(CircleShape).iridescent(animated = false).padding(2.dp)) {
    TagRow(Modifier.clip(CircleShape).background(scheme.surfaceContainerLowest), scheme.onSurface, text, R.drawable.ic_sparkle, inset = 2.dp)
  }
}

@Composable
private fun TagRow(modifier: Modifier, content: Color, text: String, icon: Int? = null, inset: Dp = 0.dp) {
  Row(
    modifier = modifier.padding(horizontal = 12.dp - inset, vertical = 6.dp - inset),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    if (icon != null) AppIcon(icon, size = 14.dp, tint = content)
    Text(text, color = content, style = MaterialTheme.typography.labelMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

/**
 * An Expressive button: big, with an icon, and corners that tighten under
 * the finger.
 */
@Composable
internal fun BigButton(
  text: String,
  @DrawableRes icon: Int?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  height: Dp = ButtonDefaults.MediumContainerHeight,
  colors: ButtonColors = ButtonDefaults.buttonColors()
) {
  Button(
    onClick = onClick,
    shapes = ButtonDefaults.shapesFor(height),
    modifier = modifier,
    colors = colors,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
  ) {
    ButtonLabel(text, icon, height)
  }
}

@Composable
private fun RowScope.ButtonLabel(text: String, icon: Int?, height: Dp) {
  if (icon != null) {
    AppIcon(icon, size = ButtonDefaults.iconSizeFor(height))
    Box(Modifier.size(ButtonDefaults.iconSpacingFor(height)))
  }
  Text(
    text = text,
    modifier = Modifier.weight(1f, fill = false),
    style = ButtonDefaults.textStyleFor(height),
    textAlign = TextAlign.Center
  )
}
