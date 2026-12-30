@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.draw

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.emojiOrDefault
import com.qiaeru.couplecards.ui.card.EmojiImage
import com.qiaeru.couplecards.ui.common.HeightClass
import com.qiaeru.couplecards.ui.common.heightClass
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.feedback.isLowEndDevice
import com.qiaeru.couplecards.ui.theme.Morphs
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.pileColors
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PARTY_MS = 1_900L

/**
 * The send-off of a card the couple is going to play: its picture bounces out
 * on a big burst, with confetti and a few words picked at random. It covers the
 * way back to Home, leaves by itself, and a tap cuts it short.
 */
@Composable
internal fun Celebration(card: Card, onDone: () -> Unit) {
  val reduced = LocalReducedMotion.current
  val scheme = MaterialTheme.colorScheme
  val pile = pileColors(card.pile)
  val accessibility = LocalAccessibilityManager.current
  val currentOnDone by rememberUpdatedState(onDone)
  val wishes = stringArrayResource(R.array.draw_played)
  val wish = remember(card) { wishes.random() }
  val confetti = remember { Confetti(if (isLowEndDevice) 1f else 2.2f) }
  val confettiColors = listOf(pile.accent, scheme.surfaceContainerLowest, scheme.secondary, scheme.tertiary, scheme.primary)

  val still = if (reduced) 1f else 0f
  val bloom = remember { Animatable(still) }
  val picture = remember { Animatable(still) }
  val words = remember { Animatable(still) }
  val dance = remember { Animatable(0f) }
  val leave = remember { Animatable(0f) }

  LaunchedEffect(card) {
    if (!reduced) {
      launch { bloom.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 260f)) }
      launch { confetti.burst(card.foil) }
      launch { dance.animateTo(1f, tween(PARTY_MS.toInt())) }
      launch {
        delay(90)
        picture.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 300f))
      }
      launch {
        delay(200)
        words.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 340f))
      }
    }
    delay(accessibility?.calculateRecommendedTimeoutMillis(PARTY_MS, containsText = true) ?: PARTY_MS)
    leave.animateTo(1f, tween(220))
    currentOnDone()
  }
  BackHandler { currentOnDone() }

  val backdrop = remember { Path() }
  val backdropColor = lerp(pile.container, pile.accent, 0.28f)
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      // Opaque from the first frame: Home is already coming back underneath, and
      // would show through a fade in.
      .graphicsLayer { alpha = 1f - leave.value }
      .background(pile.container)
      .pointerInput(Unit) { detectTapGestures { currentOnDone() } },
    contentAlignment = Alignment.Center
  ) {
    val side = min(maxWidth * 0.58f, maxHeight * 0.36f)
    Canvas(Modifier.fillMaxSize()) {
      // The burst settles into a cookie as it grows. It starts about the size
      // of the shape behind the card, which it takes over from.
      Morphs.stage.toPath((1f - bloom.value).coerceIn(0f, 1f), backdrop)
      drawShape(backdrop, backdropColor, center, side.toPx() * 2.3f * (0.8f + 0.2f * bloom.value), degrees = 60f * dance.value)
    }
    Column(
      modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
      Box(
        modifier = Modifier
          .size(side)
          .graphicsLayer {
            val leaving = 1f + 0.25f * leave.value
            scaleX = bloom.value * leaving
            scaleY = bloom.value * leaving
          }
          .drawBehind {
            Morphs.stage.toPath(1f, backdrop)
            drawShape(backdrop, pile.accent, center, size.minDimension, degrees = -120f * dance.value)
          },
        contentAlignment = Alignment.Center
      ) {
        EmojiImage(
          card.emojiOrDefault(),
          Modifier.fillMaxSize(0.56f).graphicsLayer {
            scaleX = picture.value
            scaleY = picture.value
            // Sways from side to side, less and less.
            rotationZ = 14f * sin(dance.value * 6 * PI.toFloat()) * (1f - dance.value)
          }
        )
      }
      Text(
        text = wish,
        modifier = Modifier
          .graphicsLayer {
            val p = words.value
            alpha = p.coerceIn(0f, 1f)
            scaleX = 0.6f + 0.4f * p
            scaleY = 0.6f + 0.4f * p
            translationY = (1f - p) * 40.dp.toPx()
          }
          .semantics { liveRegion = LiveRegionMode.Polite },
        color = pile.onContainer,
        style = with(MaterialTheme.typography) {
          if (heightClass() == HeightClass.REGULAR) displayMediumEmphasized else displaySmallEmphasized
        },
        textAlign = TextAlign.Center
      )
    }
    Canvas(Modifier.fillMaxSize()) {
      with(confetti) { draw(confettiColors) }
    }
  }
}
