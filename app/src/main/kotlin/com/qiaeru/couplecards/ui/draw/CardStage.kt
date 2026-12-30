@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.draw

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.ResolvedText
import com.qiaeru.couplecards.ui.card.CARD_ASPECT
import com.qiaeru.couplecards.ui.card.CardBack
import com.qiaeru.couplecards.ui.card.CardFront
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.HeightClass
import com.qiaeru.couplecards.ui.common.Sheet
import com.qiaeru.couplecards.ui.common.heightClass
import com.qiaeru.couplecards.ui.common.isShortLandscape
import com.qiaeru.couplecards.ui.feedback.EaseInOut
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.feedback.SoundSynth
import com.qiaeru.couplecards.ui.feedback.isLowEndDevice
import com.qiaeru.couplecards.ui.theme.Morphs
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.pileColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// The charge starts before the entrance spring has fully settled.
private const val ENTER_MS = 480L
private const val CHARGE_MS = (SoundSynth.CHARGE_SECONDS * 1_000).toInt()
private const val REVEAL_DELAY_MS = 550L
private const val REDUCED_DELAY_MS = 150L

private val EaseIn = CubicBezierEasing(0.5f, 0f, 0.75f, 0f)

/** For a thrown card, which already has some speed when the finger lets go. */
private val EaseAway = CubicBezierEasing(0.4f, 0.1f, 1f, 1f)

private const val TILT_MAX = 14f
private const val ORIENTATION_CLAMP = 22f
private const val DRAG_THRESHOLD = 8f
private const val SWIPE_MIN = 90f
private const val SWIPE_FULL = 120f
private const val SWIPE_RATIO = 1.5f
private const val FLICK_VELOCITY = 450f
private const val EXIT_MS = 320
private const val BAN_MS = 340

/** How a card leaves the stage, once its fate is chosen. */
internal enum class CardExit { SKIP, PLAY, BAN }

/**
 * The draw stage: a big shape turns behind the card. On a draw the card
 * springs in, shakes as the shape on its back swells into a burst, flips
 * over with a bounce and throws confetti. It then floats, tilts under the
 * finger or with the phone, and is swiped left to skip or right to play
 * when [swipeEnabled]. A choice sets [exit]: the card leaves in its own way,
 * then [onGone] comes.
 *
 * [animateReveal] false shows the card already turned over (a preview, or
 * a draw restored after a rotation). [cardModifier] goes on the card itself.
 * [onLanded] comes as the face shows, [onRevealed] once the texts have too.
 */
@Composable
internal fun CardStage(
  card: Card,
  label: String,
  text: ResolvedText,
  animateReveal: Boolean,
  swipeEnabled: Boolean,
  modifier: Modifier = Modifier,
  cardModifier: Modifier = Modifier,
  corner: @Composable () -> Unit = {},
  exit: CardExit? = null,
  onRevealStart: () -> Unit = {},
  onCharge: () -> Unit = {},
  onLanded: () -> Unit = {},
  onRevealed: () -> Unit = {},
  onSwipeThreshold: () -> Unit = {},
  onSwipe: (CardExit) -> Unit = {},
  onGone: (CardExit) -> Unit = {}
) {
  val reduced = LocalReducedMotion.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val confetti = remember { Confetti(if (isLowEndDevice) 0.5f else 1f) }
  val scheme = MaterialTheme.colorScheme
  val pile = pileColors(card.pile)
  val confettiColors = listOf(pile.accent, scheme.surfaceContainerLowest, scheme.secondary, scheme.tertiary, scheme.primary)
  val currentOnRevealed by rememberUpdatedState(onRevealed)
  val currentOnRevealStart by rememberUpdatedState(onRevealStart)
  val currentOnCharge by rememberUpdatedState(onCharge)
  val currentOnLanded by rememberUpdatedState(onLanded)
  val currentOnSwipe by rememberUpdatedState(onSwipe)
  val currentOnThreshold by rememberUpdatedState(onSwipeThreshold)
  val currentOnGone by rememberUpdatedState(onGone)

  // A preview starts turned over, or its first frame would show the back.
  val alpha = remember { Animatable(if (animateReveal) 0f else 1f) }
  val scale = remember { Animatable(if (animateReveal) 0.5f else 1f) }
  val lift = remember { Animatable(0f) }
  val turn = remember { Animatable(if (animateReveal) 0f else 180f) }
  val charge = remember { Animatable(0f) }
  val burst = remember { Animatable(0f) }
  val float = remember { Animatable(0f) }
  var textShown by remember { mutableStateOf(!animateReveal) }
  var faceReady by remember { mutableStateOf(!animateReveal) }
  var cascade by remember { mutableStateOf(false) }
  var settled by remember { mutableStateOf(false) }
  var revealed by remember { mutableStateOf(false) }
  // From the entrance to the last confetti. Recent phones hold animations to
  // 60 Hz unless asked for more; the slow loops that follow do not need it.
  var lively by remember { mutableStateOf(animateReveal) }

  // Tilt and swipe, written by the gesture and the gyroscope.
  var tx by remember { mutableFloatStateOf(0f) }
  var tz by remember { mutableFloatStateOf(0f) }
  var rx by remember { mutableFloatStateOf(0f) }
  var ry by remember { mutableFloatStateOf(0f) }
  var skipLabel by remember { mutableFloatStateOf(0f) }
  var playLabel by remember { mutableFloatStateOf(0f) }
  var explaining by rememberSaveable(card.id) { mutableStateOf(false) }
  var exitAlpha by remember { mutableFloatStateOf(1f) }
  var dragging by remember { mutableStateOf(false) }
  var returnJob by remember { mutableStateOf<Job?>(null) }
  // Read in composition to take the back away: only the crossing of
  // the edge must recompose the stage, not every frame of the flip.
  val showFace by remember { computedStateOf { turn.value > 90f } }

  LaunchedEffect(card.id) {
    confetti.clear()
    lively = animateReveal
    revealed = false
    settled = false
    textShown = false
    cascade = false
    tx = 0f; tz = 0f; rx = 0f; ry = 0f
    skipLabel = 0f; playLabel = 0f; exitAlpha = 1f
    charge.snapTo(0f)
    burst.snapTo(0f)
    float.snapTo(0f)

    if (!animateReveal) {
      alpha.snapTo(1f); scale.snapTo(1f); lift.snapTo(0f); turn.snapTo(180f)
      textShown = true
      settled = true
      revealed = true
      currentOnRevealed()
      return@LaunchedEffect
    }

    alpha.snapTo(0f); scale.snapTo(if (reduced) 1f else 0.4f); lift.snapTo(if (reduced) 0f else 160f)
    turn.snapTo(0f)
    faceReady = reduced
    currentOnRevealStart()
    delay(30)
    if (reduced) {
      alpha.animateTo(1f, tween(300))
      turn.animateTo(180f, tween(400))
      currentOnLanded()
      lively = false
    } else {
      launch { alpha.animateTo(1f, tween(160)) }
      launch { lift.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 380f)) }
      launch { scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f)) }
      delay(ENTER_MS)
      // The face is composed here, hidden, while the card barely moves: doing
      // it as the card turns over would freeze the flip.
      faceReady = true
      currentOnCharge()
      // Charge: the card shrinks and shakes harder and harder, holding back.
      launch { scale.animateTo(0.88f, tween(CHARGE_MS, easing = EaseIn)) }
      charge.animateTo(1f, tween(CHARGE_MS, easing = EaseIn)) {
        // Dies out at the very end, so the flip starts from a straight card.
        tz = sin(value * 46f) * 5f * value * ((1f - value) * 10f).coerceAtMost(1f)
      }
      launch {
        lift.animateTo(0f, keyframes {
          durationMillis = 520
          lift.value at 0 using EaseInOut
          -44f at 234 using EaseInOut
        })
      }
      launch { scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 320f)) }
      launch { burst.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 200f)) }
      launch { turn.animateTo(180f, spring(dampingRatio = 0.6f, stiffness = 150f)) }
      snapshotFlow { turn.value > 150f }.first { it }
      launch {
        confetti.burst(card.foil)
        lively = false
      }
      currentOnLanded()
      cascade = true
    }

    settled = true
    textShown = true
    delay(if (reduced) REDUCED_DELAY_MS else REVEAL_DELAY_MS)
    revealed = true
    currentOnRevealed()
  }

  // The revealed card floats gently. A held card stays still, or it would bob
  // against the swipe label.
  LaunchedEffect(settled, reduced, dragging) {
    if (!settled || reduced) return@LaunchedEffect
    if (dragging) {
      float.animateTo(0f, tween(150))
      return@LaunchedEffect
    }
    delay(600)
    while (isActive) {
      float.animateTo(-7f, tween(2_250, easing = EaseInOut))
      float.animateTo(0f, tween(2_250, easing = EaseInOut))
    }
  }

  // Reduced motion keeps the shape still: no loop, so no frame either.
  val spin = if (reduced) null else rememberInfiniteTransition(label = "stage").animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing)),
    label = "spin"
  )
  val morph = Morphs.stage
  val backdrop = remember { Path() }
  // What [backdrop] holds: the shape only changes during the charge.
  val backdropAt = remember { floatArrayOf(-1f) }
  val backdropColor = lerp(pile.container, pile.accent, 0.28f)

  fun smoothReturn() {
    returnJob?.cancel()
    val start = floatArrayOf(tx, tz, rx, ry, skipLabel, playLabel)
    returnJob = scope.launch {
      val progress = Animatable(0f)
      progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 400f)) {
        val k = 1f - value
        tx = start[0] * k; tz = start[1] * k; rx = start[2] * k; ry = start[3] * k
        skipLabel = max(0f, start[4] * k); playLabel = max(0f, start[5] * k)
      }
    }
  }

  fun applyTilt(x: Float, y: Float) {
    if (reduced) return
    rx = x.coerceIn(-TILT_MAX, TILT_MAX)
    ry = y.coerceIn(-TILT_MAX, TILT_MAX)
  }

  val resumed = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
  GyroTilt(enabled = revealed && !reduced && resumed) { x, y ->
    if (dragging || returnJob?.isActive == true) return@GyroTilt
    if (abs(x) + abs(y) < 0.6f) {
      rx = 0f; ry = 0f
    } else {
      applyTilt(x, y)
    }
  }

  val tier = heightClass()
  val landscape = isShortLandscape()
  val frameRate = Modifier.preferredFrameRate(if (lively) FrameRateCategory.High else FrameRateCategory.Default)
  BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    // The stage sizes, from tall phones down to a phone on its side.
    val (stageW, stageH) = when {
      landscape -> minOf(245f, maxHeight.value * 0.57f, maxWidth.value) to min(360f, maxHeight.value * 0.84f)
      tier == HeightClass.TINY -> min(260f, maxWidth.value * 0.72f) to min(360f, maxHeight.value * 0.6f)
      tier == HeightClass.SHORT -> min(300f, maxWidth.value * 0.8f) to min(420f, maxHeight.value * 0.64f)
      else -> min(340f, maxWidth.value * 0.82f) to min(500f, maxHeight.value * 0.72f)
    }
    val cardW = min(stageW, stageH * CARD_ASPECT)
    val cardH = cardW / CARD_ASPECT

    Canvas(Modifier.fillMaxSize().then(frameRate)) {
      val c = charge.value
      val b = burst.value
      val at = (c * (1f - b)).coerceIn(0f, 1f)
      if (at != backdropAt[0]) {
        morph.toPath(at, backdrop)
        backdropAt[0] = at
      }
      drawShape(
        path = backdrop,
        color = backdropColor,
        center = Offset(size.width / 2, size.height / 2),
        side = cardH.dp.toPx() * (1.16f + 0.3f * c - 0.16f * b),
        degrees = (spin?.value ?: 0f) + 90f * c
      )
    }

    // The tilt layer carries the swipe; the flip layer inside it the reveal.
    Box(
      modifier = Modifier
        .size(cardW.dp, cardH.dp)
        .then(frameRate)
        .then(cardModifier)
        // Before the layer below: inside it, the positions would follow the card
        // as it moves, and the swipe would chase its own tail.
        .pointerInput(swipeEnabled) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!revealed) return@awaitEachGesture
            val start = down.position
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var mode = 0 // 0 idle, 1 swipe, 2 tilt
            var past = false
            var last = down.position
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              last = change.position
              if (!change.pressed) break
              val dx = (change.position.x - start.x) / density.density
              val dy = (change.position.y - start.y) / density.density
              if (mode == 0) {
                if (abs(dx) < DRAG_THRESHOLD && abs(dy) < DRAG_THRESHOLD) continue
                // A drag takes over from an in-flight return; a plain tap leaves
                // it running, or the card would stay frozen off-center.
                returnJob?.cancel()
                mode = if (swipeEnabled) 1 else 2
                dragging = true
              }
              change.consume()
              if (mode == 1) {
                tracker.addPosition(change.uptimeMillis, change.position)
                tx = dx
                tz = dx * 0.08f
                rx = 0f; ry = 0f
                val isPast = abs(dx) >= SWIPE_MIN
                if (isPast != past) {
                  past = isPast
                  if (isPast) currentOnThreshold()
                }
                val intensity = min(abs(dx) / SWIPE_FULL, 1f)
                playLabel = if (dx > 0) intensity else 0f
                skipLabel = if (dx < 0) intensity else 0f
              } else {
                val px = (change.position.x / size.width).coerceIn(0f, 1f)
                val py = (change.position.y / size.height).coerceIn(0f, 1f)
                applyTilt(-((py - 0.5f) / 0.5f) * TILT_MAX, ((px - 0.5f) / 0.5f) * TILT_MAX)
              }
            }
            dragging = false
            if (mode == 1) {
              val dx = (last.x - start.x) / density.density
              val dy = (last.y - start.y) / density.density
              val velocity = tracker.calculateVelocity().x / density.density
              val fast = abs(velocity) > FLICK_VELOCITY
              // Thrown back toward the middle: the player changed their mind.
              val takenBack = fast && sign(velocity) != sign(dx)
              val flick = fast && abs(dx) > 30 && abs(dx) > abs(dy)
              val distance = abs(dx) > SWIPE_MIN && abs(dx) > abs(dy) * SWIPE_RATIO
              if (!takenBack && (flick || distance)) {
                val direction = sign(dx).toInt()
                revealed = false
                currentOnSwipe(if (direction > 0) CardExit.PLAY else CardExit.SKIP)
              } else {
                smoothReturn()
              }
            } else if (mode == 2) {
              smoothReturn()
            }
          }
        }
        .graphicsLayer {
          translationX = tx.dp.toPx()
          rotationZ = tz
          rotationX = rx
          rotationY = ry
          this.alpha = exitAlpha
          compositingStrategy = CompositingStrategy.ModulateAlpha
          cameraDistance = 22f * this.density
        }
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            this.alpha = alpha.value
            // Fades each drawing by itself: the default draws the whole card
            // aside first, which is slower and cuts its shadow off.
            compositingStrategy = CompositingStrategy.ModulateAlpha
            scaleX = scale.value
            scaleY = scale.value
            translationY = (lift.value + float.value).dp.toPx()
            rotationY = turn.value
            cameraDistance = 22f * this.density
          }
      ) {
        if (!showFace) {
          CardBack(card.pile, Modifier.fillMaxSize(), charge = { charge.value })
        }
        if (faceReady) {
          CardFront(
            card = card,
            label = label,
            text = text,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                rotationY = 180f
                this.alpha = if (turn.value > 90f) 1f else 0f
              }
              .then(if (showFace) Modifier else Modifier.clearAndSetSemantics {}),
            textShown = textShown,
            cascade = cascade,
            // A preview shows a card, it does not draw one.
            announce = revealed && swipeEnabled,
            tilt = { Offset(ry / TILT_MAX, -rx / TILT_MAX) },
            corner = corner,
            onExplain = if (text.explanation.isEmpty()) null else ({ if (revealed) explaining = true })
          )
        }
      }
      if (swipeEnabled) {
        SwipeLabel(
          text = stringResource(R.string.draw_action_skip),
          icon = R.drawable.ic_redraw,
          container = scheme.inverseSurface,
          content = scheme.inverseOnSurface,
          progress = { skipLabel },
          modifier = Modifier.align(Alignment.Center)
        )
        SwipeLabel(
          text = stringResource(R.string.draw_action_play),
          icon = R.drawable.ic_check,
          container = pile.onContainer,
          content = pile.container,
          progress = { playLabel },
          modifier = Modifier.align(Alignment.Center)
        )
      }
    }

    // The card leaves from wherever the finger let go of it.
    LaunchedEffect(exit) {
      if (exit == null) return@LaunchedEffect
      returnJob?.cancel()
      revealed = false
      settled = false
      lively = true
      val x = tx
      val z = tz
      val swiped = abs(x) > DRAG_THRESHOLD
      suspend fun animate(ms: Int, easing: Easing, frame: (Float) -> Unit) {
        Animatable(0f).animateTo(1f, tween(ms, easing = easing)) { frame(value) }
      }
      suspend fun throwTo(direction: Int, fromX: Float, fromZ: Float) = animate(EXIT_MS, EaseAway) {
        tx = fromX + (direction * cardW * 1.3f - fromX) * it
        tz = fromZ + (direction * 18f - fromZ) * it
        exitAlpha = 1f - it
      }
      when {
        reduced -> exitAlpha = 0f
        exit == CardExit.SKIP -> {
          // A small run-up to the right before it flies off.
          if (!swiped) animate(110, EaseInOut) { tx = 26f * it; tz = 5f * it }
          throwTo(-1, tx, tz)
        }
        exit == CardExit.PLAY && swiped -> throwTo(1, x, z)
        exit == CardExit.PLAY -> {
          // Jumps for joy, wiggling, then dives into the celebration.
          launch { scale.animateTo(1.1f, spring(dampingRatio = 0.45f, stiffness = 420f)) }
          launch {
            lift.animateTo(0f, keyframes {
              durationMillis = 300
              -56f at 150 using EaseInOut
            })
          }
          animate(300, LinearEasing) { tz = 7f * sin(it * 3 * PI.toFloat()) }
          launch { scale.animateTo(1.35f, tween(130, easing = EaseIn)) }
          animate(130, EaseIn) { exitAlpha = 1f - it }
        }
        else -> {
          // Swells in surprise, then spins down the drain and goes up in smoke.
          scale.animateTo(1.07f, tween(110, easing = EaseInOut))
          launch { scale.animateTo(0.04f, tween(BAN_MS, easing = EaseIn)) }
          animate(BAN_MS, EaseIn) {
            tx = x * (1f - it)
            tz = z - 300f * it
            exitAlpha = ((1f - it) * 5f).coerceAtMost(1f)
          }
          exitAlpha = 0f
          confetti.puff()
        }
      }
      currentOnGone(exit)
    }

    if (explaining) ExplanationSheet(text, onDismiss = { explaining = false })

    val smokeColors = listOf(scheme.surfaceContainerLowest, lerp(pile.container, scheme.surfaceContainerLowest, 0.5f))
    Canvas(Modifier.fillMaxSize().then(frameRate)) {
      with(confetti) { draw(if (smoke) smokeColors else confettiColors) }
    }
  }
}

/** What the card asks for, without the jokes. */
@Composable
private fun ExplanationSheet(text: ResolvedText, onDismiss: () -> Unit) {
  val type = MaterialTheme.typography
  val scheme = MaterialTheme.colorScheme
  Sheet(text.title, onDismiss) {
    Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Text(text.description, style = type.bodyLarge, color = scheme.onSurfaceVariant)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.draw_explanation), style = type.titleMediumEmphasized, color = scheme.primary)
        Text(text.explanation, style = type.bodyLarge)
      }
    }
  }
}

/** The verdict of a swipe, popping over the card as it nears the threshold. */
@Composable
private fun SwipeLabel(
  text: String,
  icon: Int,
  container: Color,
  content: Color,
  progress: () -> Float,
  modifier: Modifier
) {
  val shape = MaterialShapes.Cookie9Sided.toShape()
  Column(
    modifier = modifier
      .graphicsLayer {
        val p = progress()
        alpha = (p * 1.6f).coerceAtMost(1f)
        scaleX = 0.5f + 0.5f * p
        scaleY = 0.5f + 0.5f * p
      }
      .size(180.dp)
      .clip(shape)
      // Sets the badge apart from the card, whose shape can have the same color.
      .background(MaterialTheme.colorScheme.surfaceContainerLowest)
      .padding(6.dp)
      .clip(shape)
      .background(container)
      .padding(28.dp)
      // The buttons below say the same.
      .clearAndSetSemantics {},
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
  ) {
    AppIcon(icon, size = 40.dp, tint = content)
    Text(text, color = content, style = MaterialTheme.typography.titleSmallEmphasized, textAlign = TextAlign.Center)
  }
}

/**
 * Tilts the card against the phone, as if it stayed in place while the phone
 * turns around it: the first reading is the rest position, and
 * the angle away from it (clamped to 22 degrees) maps to at most 14 degrees
 * of tilt.
 */
@Composable
private fun GyroTilt(enabled: Boolean, onTilt: (rx: Float, ry: Float) -> Unit) {
  val context = LocalContext.current
  val view = LocalView.current
  val currentOnTilt by rememberUpdatedState(onTilt)
  DisposableEffect(enabled, context, view) {
    if (!enabled) return@DisposableEffect onDispose {}
    val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val sensor = manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
      ?: manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    if (manager == null || sensor == null) return@DisposableEffect onDispose {}
    val matrix = FloatArray(9)
    val rest = FloatArray(9)
    var rested = false
    val angles = FloatArray(3)
    var smoothX = 0f
    var smoothY = 0f
    fun tilt(radians: Float) =
      -Math.toDegrees(radians.toDouble()).toFloat().coerceIn(-ORIENTATION_CLAMP, ORIENTATION_CLAMP) / ORIENTATION_CLAMP * TILT_MAX
    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        if (!rested) {
          matrix.copyInto(rest)
          rested = true
          return
        }
        // Not the difference of two getOrientation: its angles jump by 180
        // degrees when the phone passes upright.
        SensorManager.getAngleChange(angles, matrix, rest)
        // The sensor keeps the axes of the phone, whichever way the screen is turned.
        val (x, y) = when (view.display?.rotation) {
          Surface.ROTATION_90 -> angles[2] to -angles[1]
          Surface.ROTATION_180 -> -angles[1] to -angles[2]
          Surface.ROTATION_270 -> -angles[2] to angles[1]
          else -> angles[1] to angles[2]
        }
        // A light low-pass filter: raw sensor readings jitter at rest.
        smoothX += (tilt(x) - smoothX) * 0.25f
        smoothY += (tilt(y) - smoothY) * 0.25f
        currentOnTilt(smoothX, smoothY)
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }
    manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    onDispose { manager.unregisterListener(listener) }
  }
}
