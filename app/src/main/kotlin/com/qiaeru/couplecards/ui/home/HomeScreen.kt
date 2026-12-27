@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.draw.PileCount
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.card.EmojiImage
import com.qiaeru.couplecards.ui.common.BigButton
import com.qiaeru.couplecards.ui.common.LocalScreenPadding
import com.qiaeru.couplecards.ui.common.Logo
import com.qiaeru.couplecards.ui.common.PileClip
import com.qiaeru.couplecards.ui.common.PileCorner
import com.qiaeru.couplecards.ui.common.PileMargin
import com.qiaeru.couplecards.ui.common.Tag
import com.qiaeru.couplecards.ui.common.isShortLandscape
import com.qiaeru.couplecards.ui.common.pileKey
import com.qiaeru.couplecards.ui.common.sharedContainer
import com.qiaeru.couplecards.ui.common.windowSize
import com.qiaeru.couplecards.ui.feedback.EaseInOut
import com.qiaeru.couplecards.ui.feedback.Haptic
import com.qiaeru.couplecards.ui.feedback.Haptics
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.pileLabel
import com.qiaeru.couplecards.ui.theme.Morphs
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.pileColors
import com.qiaeru.couplecards.ui.tutorial.TARGET_PILE_HOME
import com.qiaeru.couplecards.ui.tutorial.TARGET_PILE_OUTDOOR
import com.qiaeru.couplecards.ui.tutorial.tutorialTarget
import kotlin.math.min
import kotlin.math.roundToInt

private val PileGap = 12.dp

/** Two piles that share the whole screen: the one under the finger pushes the other. */
@Composable
fun HomeScreen(
  viewModel: GameViewModel,
  onOpenDraw: (Pile) -> Unit,
  onOpenBannedCollection: () -> Unit,
  onEmptyPile: () -> Unit
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val screen = LocalScreenPadding.current
  val direction = LocalLayoutDirection.current
  val landscape = isShortLandscape()

  fun tapPile(pile: Pile) {
    // A draw is already opening: a second tap must not start another.
    if (viewModel.currentCard.value != null) return
    if (uiState.playerState.settings.vibrations) Haptics.play(context, Haptic.PILE_TAP)
    if (viewModel.startDraw(pile)) onOpenDraw(pile) else onEmptyPile()
  }

  val interactions = remember { Pile.entries.associateWith { MutableInteractionSource() } }
  val weights = Pile.entries.associateWith { pile ->
    val pressed by interactions.getValue(pile).collectIsPressedAsState()
    animateFloatAsState(if (pressed) 1.16f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "weight")
  }

  Column(
    Modifier
      .fillMaxSize()
      .padding(
        start = screen.calculateStartPadding(direction) + PileMargin,
        top = screen.calculateTopPadding(),
        end = screen.calculateEndPadding(direction) + PileMargin,
        bottom = screen.calculateBottomPadding() + if (landscape) 12.dp else 0.dp
      )
  ) {
    Logo(
      Modifier.padding(start = 12.dp, top = if (landscape) 8.dp else 20.dp, bottom = if (landscape) 8.dp else 20.dp),
      style = if (landscape) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.headlineLargeEmphasized
    )
    // Nothing but the logo until the deck is ready.
    if (!uiState.loaded) return@Column
    // Side by side on anything wider than tall, a tablet included.
    val wide = windowSize().run { width > height }
    BoxWithConstraints(Modifier.weight(1f)) {
      val low = (if (wide) maxHeight else (maxHeight - PileGap) / 2) < 220.dp
      Piles(wide, weights = { weights.getValue(it).value }) {
        for (pile in Pile.entries) {
          PileTile(
            pile = pile,
            count = uiState.pileCounts.getValue(pile),
            interaction = interactions.getValue(pile),
            low = low,
            onClick = { tapPile(pile) },
            onRestore = onOpenBannedCollection
          )
        }
      }
    }
  }
}

/**
 * Shares the room between the piles by [weights]. Read while measuring only:
 * a Row or a Column would compose both piles again on each frame of a press.
 */
@Composable
private fun Piles(wide: Boolean, weights: (Pile) -> Float, content: @Composable () -> Unit) {
  Layout(content, Modifier.fillMaxSize()) { measurables, constraints ->
    val gap = PileGap.roundToPx()
    val room = (if (wide) constraints.maxWidth else constraints.maxHeight) - gap
    val first = (room * weights(Pile.entries[0]) / (weights(Pile.entries[0]) + weights(Pile.entries[1]))).roundToInt()
    val placeables = measurables.mapIndexed { i, measurable ->
      val side = if (i == 0) first else room - first
      measurable.measure(if (wide) Constraints.fixed(side, constraints.maxHeight) else Constraints.fixed(constraints.maxWidth, side))
    }
    layout(constraints.maxWidth, constraints.maxHeight) {
      placeables[0].placeRelative(0, 0)
      if (wide) placeables[1].placeRelative(first + gap, 0) else placeables[1].placeRelative(0, first + gap)
    }
  }
}

/** A pile as a block of color, with its emoji on a big shape that never stops changing. */
@Composable
private fun PileTile(
  pile: Pile,
  count: PileCount,
  interaction: MutableInteractionSource,
  low: Boolean,
  onClick: () -> Unit,
  onRestore: () -> Unit
) {
  val reduced = LocalReducedMotion.current
  val scheme = MaterialTheme.colorScheme
  val type = MaterialTheme.typography
  val colors = pileColors(pile)
  val label = pileLabel(pile)
  val lowHint = stringResource(R.string.home_pile_lowHint)
  val aria = stringResource(
    when (pile) {
      Pile.HOME -> R.string.home_pile_home_aria
      Pile.OUTDOOR -> R.string.home_pile_outdoor_aria
    }
  )
  val left = pluralStringResource(R.plurals.home_pile_count_aria, count.remaining, count.remaining, count.total)
  val pressed by interaction.collectIsPressedAsState()
  val corner = animateDpAsState(if (pressed) 28.dp else PileCorner, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
  val container = if (count.isEmpty) scheme.surfaceContainerHigh else colors.container
  val content = if (count.isEmpty) scheme.onSurface else colors.onContainer
  val accent = if (count.isEmpty) scheme.surfaceContainerHighest else colors.accent

  val morph = when (pile) {
    Pile.HOME -> Morphs.homePile
    Pile.OUTDOOR -> Morphs.outdoorPile
  }
  val path = remember { Path() }
  val still = reduced || count.isEmpty
  val loop = if (still) null else rememberInfiniteTransition(label = "shape")
  // Read while drawing only, so the endless loop never recomposes the tile.
  val turn = loop?.animateFloat(
    0f, if (pile == Pile.HOME) 360f else -360f, infiniteRepeatable(tween(50_000, easing = LinearEasing)), label = "turn"
  )
  val breathe = loop?.animateFloat(
    0f, 1f, infiniteRepeatable(tween(6_000, easing = EaseInOut), RepeatMode.Reverse), label = "breathe"
  )
  val squeeze by animateFloatAsState(if (pressed) 1.18f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "squeeze")

  // Pop the count when it changes.
  val pop = remember { Animatable(1f) }
  var lastRemaining by remember { mutableIntStateOf(count.remaining) }
  LaunchedEffect(count.remaining) {
    if (count.remaining != lastRemaining && !reduced) {
      pop.snapTo(1.4f)
      pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
    }
    lastRemaining = count.remaining
  }

  Box(
    modifier = Modifier
      .tutorialTarget(if (pile == Pile.HOME) TARGET_PILE_HOME else TARGET_PILE_OUTDOOR)
      .sharedContainer(pileKey(pile), PileClip)
      .graphicsLayer {
        clip = true
        shape = RoundedCornerShape(corner.value)
      }
      .background(container)
      .then(
        if (count.isEmpty) {
          Modifier
        } else {
          Modifier
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .clearAndSetSemantics {
              role = Role.Button
              contentDescription = buildString {
                append(aria)
                append(", ")
                append(left)
                if (count.isLow) append(", ").append(lowHint)
              }
              onClick { onClick(); true }
            }
        }
      )
  ) {
    val tallest = if (count.isEmpty) 0.42f else 0.68f
    Box(
      Modifier
        .align(Alignment.TopEnd)
        // Sized while measuring, not in composition: a press resizes the pile.
        .layout { measurable, constraints ->
          val side = min(constraints.maxWidth * 0.66f, constraints.maxHeight * tallest).roundToInt()
          val placeable = measurable.measure(Constraints.fixed(side, side))
          layout(side, side) { placeable.placeRelative((side * 0.08f).roundToInt(), (-side * 0.1f).roundToInt()) }
        }
        .drawBehind {
          drawShape(
            morph.toPath(breathe?.value ?: 0f, path), accent,
            Offset(size.width / 2, size.height / 2), size.minDimension * squeeze, turn?.value ?: 0f
          )
        },
      contentAlignment = Alignment.Center
    ) {
      EmojiImage(
        if (pile == Pile.HOME) "house" else "city",
        Modifier.fillMaxSize(0.44f).graphicsLayer { alpha = if (count.isEmpty) 0.4f else 1f }
      )
    }
    Column(
      modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = label,
        color = content,
        style = if (low) type.headlineLargeEmphasized else type.displayMediumEmphasized,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (count.isEmpty) {
        // Takes what the name and the button leave, and shrinks to fit it.
        Text(
          text = stringResource(R.string.home_pile_empty_allBanned, label),
          modifier = Modifier.weight(1f, fill = false),
          color = scheme.onSurfaceVariant,
          autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = type.bodyMedium.fontSize, stepSize = 0.5.sp),
          style = type.bodyMedium.copy(lineHeight = 1.4.em)
        )
        BigButton(stringResource(R.string.home_pile_empty_restore), R.drawable.ic_return, onRestore, height = ButtonDefaults.MinHeight)
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Tag(
            "${count.remaining} / ${count.total}", content, container,
            Modifier.graphicsLayer {
              scaleX = pop.value
              scaleY = pop.value
            }
          )
          if (count.isLow) Tag(lowHint, scheme.error, scheme.onError)
        }
      }
    }
  }
}
