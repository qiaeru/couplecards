@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.ResolvedText
import com.qiaeru.couplecards.deck.emojiOrDefault
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.HeightClass
import com.qiaeru.couplecards.ui.common.RareTag
import com.qiaeru.couplecards.ui.common.Tag
import com.qiaeru.couplecards.ui.common.WholeWordAutoSize
import com.qiaeru.couplecards.ui.common.breakableAtHyphens
import com.qiaeru.couplecards.ui.common.heightClass
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.theme.Morphs
import com.qiaeru.couplecards.ui.theme.PileColors
import com.qiaeru.couplecards.ui.theme.cardPolygon
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.iridescent
import com.qiaeru.couplecards.ui.theme.pileColors
import com.qiaeru.couplecards.ui.theme.unitPath

/** Width over height of every full-size card. */
const val CARD_ASPECT = 0.68f

internal val CardShape = RoundedCornerShape(40.dp)
private val ArtShape = RoundedCornerShape(32.dp)
internal val TileCorner = 24.dp
internal val TileShape = RoundedCornerShape(TileCorner)

private const val CASCADE_END = 900f

// The longest word, in letters, that fits the width of a Collection tile.
private const val LONG_WORD = 13
private val Emphasized = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Only a very long word is cut; [WholeWordAutoSize] keeps the others whole. */
private fun hyphensFor(title: String) = if (title.split(' ', '-').any { it.length > LONG_WORD }) Hyphens.Auto else Hyphens.None

/**
 * The face of a card: a panel in the pile's color with the emoji on its own
 * Material shape, then the title and the text. A rare card swaps the panel
 * and the edge for a living [iridescent] film that shifts with [tilt].
 *
 * [textShown] false hides the texts (the back is still facing the user);
 * when it turns true with [cascade], they rise one after the other. [corner]
 * sits in the top right corner of the panel, and [onExplain] adds a button in
 * the bottom right one.
 */
@Composable
internal fun CardFront(
  card: Card,
  label: String,
  text: ResolvedText,
  modifier: Modifier = Modifier,
  textShown: Boolean = true,
  cascade: Boolean = false,
  announce: Boolean = true,
  tilt: () -> Offset = { Offset.Zero },
  corner: @Composable () -> Unit = {},
  onExplain: (() -> Unit)? = null
) {
  val reduced = LocalReducedMotion.current
  val scheme = MaterialTheme.colorScheme
  val type = MaterialTheme.typography
  val pile = pileColors(card.pile)
  val tier = heightClass()
  val short = tier != HeightClass.REGULAR
  val body = if (short) type.bodyMedium else type.bodyLarge
  val announcement = stringResource(R.string.draw_announce, text.title, text.description)

  val clock = remember(card.id) { Animatable(if (cascade) 0f else CASCADE_END) }
  // The draw composes the face hidden, before it turns cascade on: the clock
  // waits at 0 while the text is hidden, or the cascade would start finished.
  LaunchedEffect(card.id, textShown, cascade) {
    when {
      textShown && cascade && !reduced -> clock.animateTo(CASCADE_END, tween(CASCADE_END.toInt(), easing = LinearEasing))
      textShown -> clock.snapTo(CASCADE_END)
      else -> clock.snapTo(0f)
    }
  }
  fun Modifier.cascadeStep(delay: Int) = graphicsLayer {
    val p = Emphasized.transform(((clock.value - delay) / 600f).coerceIn(0f, 1f))
    alpha = if (textShown) p else 0f
    translationY = (1f - p) * 28.dp.toPx()
  }

  // On a short card, a very large font would cut the text off. The explanation
  // sheet shows it at its full size.
  val density = LocalDensity.current
  val capped = if (short) Density(density.density, density.fontScale.coerceAtMost(1.3f)) else density
  CompositionLocalProvider(LocalDensity provides capped) {
    Box(
      modifier = modifier
        .aspectRatio(CARD_ASPECT)
        .shadow(12.dp, CardShape)
        .background(scheme.surfaceContainerLowest)
        .then(if (card.foil) Modifier.iridescent(tilt = tilt).padding(6.dp) else Modifier)
        .semantics(mergeDescendants = true) {
          if (announce) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = announcement
          }
        }
    ) {
      Column(
        Modifier
          .fillMaxSize()
          .clip(if (card.foil) RoundedCornerShape(34.dp) else CardShape)
          .background(scheme.surfaceContainerLowest)
          .padding(if (card.foil) 6.dp else 10.dp)
      ) {
        Box(
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(ArtShape)
            .then(if (card.foil) Modifier.iridescent(tilt = tilt) else Modifier.background(pile.container))
        ) {
          CardArt(card, pile, still = reduced, emojiSize = if (short) 72.dp else 112.dp)
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Tag(label, pile.accent, pile.onAccent)
            if (card.foil) RareTag(stringResource(R.string.draw_foil_rare))
          }
          Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { corner() }
          if (onExplain != null && textShown) {
            FilledIconButton(
              onClick = onExplain,
              modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).cascadeStep(280),
              colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.surfaceContainerLowest,
                contentColor = scheme.onSurface
              )
            ) { AppIcon(R.drawable.ic_help, stringResource(R.string.draw_action_explain), 20.dp) }
          }
        }
        Column(
          modifier = Modifier.leaveRoomForArt().padding(
            start = 14.dp,
            top = if (short) 12.dp else 18.dp,
            end = 14.dp,
            bottom = if (short) 8.dp else 14.dp
          ),
          verticalArrangement = Arrangement.spacedBy(if (short) 4.dp else 8.dp)
        ) {
          val titleStyle = if (short) type.titleLargeEmphasized else type.headlineMediumEmphasized
          Text(
            text = text.title.breakableAtHyphens(),
            modifier = Modifier.cascadeStep(0),
            color = scheme.onSurface,
            autoSize = WholeWordAutoSize(min = 8f, max = titleStyle.fontSize.value),
            style = titleStyle.copy(lineHeight = 1.28.em, lineBreak = LineBreak.Heading, hyphens = hyphensFor(text.title)),
            maxLines = 3
          )
          Text(
            text = text.description,
            modifier = Modifier.cascadeStep(140),
            color = scheme.onSurfaceVariant,
            // Shrinks only when a very large font would not fit the card.
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = body.fontSize, stepSize = 0.5.sp),
            style = body.copy(lineBreak = LineBreak.Paragraph, lineHeight = 1.45.em)
          )
        }
      }
    }
  }
}

/** Leaves the art at least a quarter of the card, and enough for its two buttons one above the other. */
private fun Modifier.leaveRoomForArt() = layout { measurable, constraints ->
  val room = maxOf(constraints.maxHeight / 4, 106.dp.roundToPx())
  val placeable = measurable.measure(constraints.copy(maxHeight = (constraints.maxHeight - room).coerceAtLeast(0)))
  layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** The emoji on the shape of its card, which turns slowly behind it. */
@Composable
private fun CardArt(card: Card, pile: PileColors, still: Boolean, emojiSize: Dp) {
  val path = cardPolygon(card.id).unitPath()
  val turn = if (still) null else rememberInfiniteTransition(label = "art").animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(48_000, easing = LinearEasing)),
    label = "turn"
  )
  val color = if (card.foil) MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.82f) else pile.accent
  Box(
    Modifier
      .fillMaxSize()
      .drawBehind {
        drawShape(path, color, Offset(size.width / 2, size.height * 0.52f), size.minDimension * 0.8f, turn?.value ?: 0f)
      },
    contentAlignment = Alignment.Center
  ) {
    EmojiImage(card.emojiOrDefault(), Modifier.padding(top = 12.dp).size(emojiSize))
  }
}

/**
 * The back of a card: the logo on a shape that turns from a cookie into a
 * burst as [charge] goes from 0 to 1.
 */
@Composable
internal fun CardBack(pile: Pile, modifier: Modifier = Modifier, charge: () -> Float = { 0f }) {
  val colors = pileColors(pile)
  val morph = Morphs.cardBack
  val path = remember { Path() }
  val ring = lerp(colors.accent, colors.container, 0.22f)
  Box(
    modifier = modifier
      .aspectRatio(CARD_ASPECT)
      .shadow(12.dp, CardShape)
      .background(colors.accent)
      .drawBehind {
        val p = charge()
        val center = Offset(size.width / 2, size.height / 2)
        val shape = morph.toPath(p.coerceIn(0f, 1f), path)
        drawShape(shape, ring, center, size.width * (1.12f + 0.4f * p), -120f * p)
        drawShape(shape, colors.container, center, size.width * (0.66f + 0.06f * p), 240f * p)
      },
    contentAlignment = Alignment.Center
  ) {
    Icon(
      painter = painterResource(R.drawable.ic_logo),
      contentDescription = null,
      modifier = Modifier.size(84.dp),
      tint = colors.onContainer
    )
  }
}

/** A discovered card in the Collection: the emoji on its shape, over the title. [faded] dims all but the title. */
@Composable
internal fun MiniCardFront(card: Card, title: String, modifier: Modifier = Modifier, faded: Boolean = false) {
  val scheme = MaterialTheme.colorScheme
  val pile = pileColors(card.pile)
  val path = cardPolygon(card.id).unitPath()
  val shapeColor: Color = if (card.foil && !faded) scheme.surfaceContainerLowest.copy(alpha = 0.82f) else pile.accent
  Column(
    modifier = modifier
      .clip(TileShape)
      .then(
        when {
          faded -> Modifier.background(scheme.surfaceContainerHigh)
          card.foil -> Modifier.iridescent(animated = false)
          else -> Modifier.background(pile.container)
        }
      )
      .padding(6.dp)
  ) {
    Box(
      Modifier
        .fillMaxWidth()
        .weight(1f)
        .graphicsLayer { alpha = if (faded) 0.4f else 1f }
        .drawBehind { drawShape(path, shapeColor, Offset(size.width / 2, size.height / 2), size.minDimension * 0.94f) },
      contentAlignment = Alignment.Center
    ) {
      EmojiImage(card.emojiOrDefault(), Modifier.size(42.dp))
    }
    Text(
      text = title.breakableAtHyphens(),
      modifier = Modifier
        .fillMaxWidth()
        .then(
          if (card.foil && !faded) {
            Modifier.clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainerLowest)
          } else {
            Modifier
          }
        )
        .padding(horizontal = 8.dp, vertical = 7.dp),
      color = when {
        faded -> scheme.onSurfaceVariant
        card.foil -> scheme.onSurface
        else -> pile.onContainer
      },
      // A long title shrinks a little before it or one of its words gets cut.
      autoSize = WholeWordAutoSize(min = 9f, max = MaterialTheme.typography.labelMediumEmphasized.fontSize.value),
      style = MaterialTheme.typography.labelMediumEmphasized.copy(hyphens = hyphensFor(title), lineBreak = LineBreak.Heading),
      minLines = 2,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis
    )
  }
}
