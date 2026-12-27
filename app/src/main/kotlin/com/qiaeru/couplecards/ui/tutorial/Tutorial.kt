package com.qiaeru.couplecards.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.pileLabel
import kotlin.math.max
import kotlin.math.min

/** Where the parts of the screen the tour points at sit, in root coordinates. */
class TutorialTargets {
  internal val rects = mutableStateMapOf<String, Rect>()
}

val LocalTutorialTargets = staticCompositionLocalOf { TutorialTargets() }

internal const val TARGET_PILE_HOME = "pile_home"
internal const val TARGET_PILE_OUTDOOR = "pile_outdoor"
internal const val TARGET_NAV = "nav"

/** Marks this element as something the tour can point at. */
@Composable
internal fun Modifier.tutorialTarget(key: String): Modifier {
  val targets = LocalTutorialTargets.current
  return onGloballyPositioned { targets.rects[key] = it.boundsInRoot() }
}

@Composable
fun ProvideTutorialTargets(targets: TutorialTargets, content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalTutorialTargets provides targets, content = content)
}

private class Step(
  val target: (Map<String, Rect>) -> Rect?,
  val body: @Composable () -> Unit
)

private fun union(a: Rect?, b: Rect?): Rect? = when {
  a == null -> b
  b == null -> a
  else -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), max(a.right, b.right), max(a.bottom, b.bottom))
}

/**
 * The guided tour: the screen dims around the part being explained (a
 * pile, both piles, the navigation), and a bubble beside it says what it does.
 * A tap anywhere goes on.
 */
@Composable
fun TutorialOverlay(onFinish: () -> Unit) {
  val targets = LocalTutorialTargets.current
  val reduced = LocalReducedMotion.current
  val steps = remember {
    listOf(
      Step({ null }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(stringResource(R.string.tutorial_welcome_title), style = MaterialTheme.typography.headlineMediumEmphasized)
          Text(stringResource(R.string.tutorial_welcome_text))
        }
      },
      Step({ it[TARGET_PILE_HOME] }) { Text(stringResource(R.string.tutorial_home, pileLabel(Pile.HOME))) },
      Step({ it[TARGET_PILE_OUTDOOR] }) { Text(stringResource(R.string.tutorial_outdoor, pileLabel(Pile.OUTDOOR))) },
      Step({ union(it[TARGET_PILE_HOME], it[TARGET_PILE_OUTDOOR]) }) { Text(stringResource(R.string.tutorial_draw)) },
      Step({ null }) { Text(stringResource(R.string.tutorial_choices)) },
      Step({ it[TARGET_NAV] }) { Text(stringResource(R.string.tutorial_nav)) }
    )
  }
  var index by rememberSaveable { mutableIntStateOf(0) }
  val last = index == steps.lastIndex
  fun next() {
    if (last) onFinish() else index++
  }
  BackHandler {
    if (index > 0) index-- else onFinish()
  }

  val step = steps[index]
  val hole = step.target(targets.rects)
  val padding = with(LocalDensity.current) { 6.dp.toPx() }
  val holeRect = hole?.inflate(padding)
  val motion = MaterialTheme.motionScheme
  // Without a target the hole stays where it was and closes on itself,
  // so the light does not fly across the screen for nothing.
  var lastHole by remember { mutableStateOf(Rect(Offset.Zero, Size.Zero)) }
  if (holeRect != null) lastHole = holeRect
  val animated by animateValueAsState(
    targetValue = lastHole,
    typeConverter = Rect.VectorConverter,
    animationSpec = if (reduced) snap() else motion.defaultSpatialSpec(),
    label = "hole"
  )
  val open by animateFloatAsState(
    if (holeRect != null) 1f else 0f, if (reduced) snap() else motion.defaultSpatialSpec(), label = "open"
  )
  val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f)
  // The hole animates, so the scrim redraws every frame: keep one Path and
  // rewind it instead of allocating a new one each frame.
  val scrimPath = remember { Path() }
  val stepLabel = stringResource(R.string.tutorial_step, index + 1, steps.size)
  val skipLabel = stringResource(R.string.tutorial_skip)

  Box(
    Modifier
      .fillMaxSize()
      .semantics { paneTitle = stepLabel }
  ) {
    // The dimmed room with its lit hole. Tapping it moves on.
    Canvas(
      Modifier
        .fillMaxSize()
        // With a keyboard, the buttons of the bubble do it.
        .focusProperties { canFocus = false }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { next() }
        .clearAndSetSemantics {}
    ) {
      val lit = Rect(animated.center, 0f).let { closed -> lerp(closed, animated, open.coerceAtLeast(0f)) }
      val radius = min(54.dp.toPx(), lit.minDimension / 2)
      drawPath(
        scrimPath.apply {
          rewind()
          fillType = PathFillType.EvenOdd
          addRect(Rect(Offset.Zero, size))
          if (open > 0.01f) addRoundRect(RoundRect(lit, CornerRadius(radius)))
        },
        scrim
      )
    }

    // The bubble goes on the side of the hole with the most room, or in the
    // middle of the screen when nothing is lit.
    Layout(
      content = {
        AnimatedContent(
          targetState = index,
          transitionSpec = {
            if (reduced) {
              fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
              (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), 0.8f)) togetherWith fadeOut(motion.fastEffectsSpec())
            }
          },
          label = "bubble"
        ) { step ->
          Bubble(
            stepCount = steps.size,
            index = step,
            stepLabel = stringResource(R.string.tutorial_step, step + 1, steps.size),
            skipLabel = skipLabel,
            last = step == steps.lastIndex,
            onSkip = onFinish,
            onNext = ::next,
            body = steps[step].body
          )
        }
      },
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp)
    ) { measurables, constraints ->
      val bubble = measurables.first().measure(
        Constraints(maxWidth = minOf(constraints.maxWidth, 380.dp.roundToPx()), maxHeight = constraints.maxHeight)
      )
      layout(constraints.maxWidth, constraints.maxHeight) {
        val x = (constraints.maxWidth - bubble.width) / 2
        // The layout starts below the system bars: hole coordinates are in
        // the root, so shift them into this box first.
        val origin = coordinates?.let { it.localToRoot(Offset.Zero) } ?: Offset.Zero
        val gap = 16.dp.roundToPx()
        val y = if (holeRect == null) {
          (constraints.maxHeight - bubble.height) / 2
        } else {
          val top = holeRect.top - origin.y
          val bottom = holeRect.bottom - origin.y
          val below = constraints.maxHeight - bottom
          if (below >= top) bottom.toInt() + gap else top.toInt() - gap - bubble.height
        }
        bubble.place(x, y.coerceIn(0, max(0, constraints.maxHeight - bubble.height)))
      }
    }
  }
}

@Composable
private fun Bubble(
  stepCount: Int,
  index: Int,
  stepLabel: String,
  skipLabel: String,
  last: Boolean,
  onSkip: () -> Unit,
  onNext: () -> Unit,
  body: @Composable () -> Unit
) {
  // With a keyboard, each step is a new bubble: without this, the focus would
  // land on Skip and a second press of Enter would end the tour.
  val next = remember { FocusRequester() }
  val inputMode = LocalInputModeManager.current
  LaunchedEffect(Unit) {
    if (inputMode.inputMode == InputMode.Keyboard) next.requestFocus()
  }
  Surface(
    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLargeIncreased,
    color = MaterialTheme.colorScheme.surfaceContainerHigh
  ) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
      ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
        // Scrolls with a very large font, so the buttons stay in sight.
        Box(
          Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .semantics { liveRegion = LiveRegionMode.Polite }
        ) { body() }
      }
      LinearWavyProgressIndicator(
        progress = { (index + 1f) / stepCount },
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = stepLabel }
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
      ) {
        if (!last) TextButton(onClick = onSkip, shapes = ButtonDefaults.shapes()) { Text(skipLabel) }
        Button(onClick = onNext, modifier = Modifier.focusRequester(next), shapes = ButtonDefaults.shapes()) {
          Text(stringResource(if (last) R.string.tutorial_done else R.string.tutorial_next))
        }
      }
    }
  }
}
