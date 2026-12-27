package com.qiaeru.couplecards.ui.common

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.qiaeru.couplecards.deck.Pile

/** The scope that lets a pile grow into the draw screen; null in previews. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** What the system bars and the floating navigation cover on each side. */
val LocalScreenPadding = compositionLocalOf { PaddingValues(0.dp) }

// Barely bounces: a full-screen container that overshoots shows its edges.
private val ContainerSpring = spring(dampingRatio = 0.9f, stiffness = 500f, visibilityThreshold = Rect.VisibilityThreshold)

fun pileKey(pile: Pile) = "pile-${pile.name}"
fun cardKey(cardId: String) = "card-$cardId"

// The new content fades in over the old one, which stays solid until it is
// covered: with both half transparent, the background would show through.
private const val COVER_MS = 140
private val Cover = fadeIn(tween(COVER_MS))
private val Uncover = fadeOut(tween(100, delayMillis = COVER_MS))

/** The corners of a pile and its distance to the edges of the screen. */
val PileCorner = 48.dp
val PileMargin = 12.dp

/** Rounds a pile less and less as it reaches the edges of the screen. */
@OptIn(ExperimentalSharedTransitionApi::class)
val PileClip = overlayClip { bounds, density ->
  with(density) { PileCorner.toPx() * (bounds.left / PileMargin.toPx()).coerceIn(0f, 1f) }
}

/** The clip of an element that keeps the same [corner] all along. */
@OptIn(ExperimentalSharedTransitionApi::class)
fun roundedClip(corner: Dp) = overlayClip { _, density -> with(density) { corner.toPx() } }

@OptIn(ExperimentalSharedTransitionApi::class)
private fun overlayClip(corner: (Rect, Density) -> Float) = object : SharedTransitionScope.OverlayClip {
  override fun getClipPath(
    sharedContentState: SharedTransitionScope.SharedContentState,
    bounds: Rect,
    layoutDirection: LayoutDirection,
    density: Density
  ): Path = Path().apply {
    // A new path each time: two transitions can overlap and share this clip.
    addRoundRect(RoundRect(bounds, CornerRadius(corner(bounds, density))))
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val Unclipped = object : SharedTransitionScope.OverlayClip {
  override fun getClipPath(
    sharedContentState: SharedTransitionScope.SharedContentState,
    bounds: Rect,
    layoutDirection: LayoutDirection,
    density: Density
  ): Path? = null
}

/**
 * Morphs this element into the one with the same [key] on the next screen,
 * cut by [clip] on the way. Without a clip, the element is not cut at all and
 * keeps its shadow.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedContainer(key: String, clip: SharedTransitionScope.OverlayClip? = null): Modifier {
  val transition = LocalSharedTransition.current ?: return this
  val screen = LocalNavAnimatedContentScope.current
  val entering = screen.transition.targetState == EnterExitState.Visible
  return with(transition) {
    this@sharedContainer.sharedBounds(
      sharedContentState = rememberSharedContentState(key),
      animatedVisibilityScope = screen,
      enter = Cover,
      exit = Uncover,
      boundsTransform = { _, _ -> ContainerSpring },
      resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
        // Crop cuts at the bounds whatever the clip says.
        if (clip == null) ContentScale.FillWidth else ContentScale.Crop
      ),
      zIndexInOverlay = if (entering) 1f else 0f,
      clipInOverlayDuringTransition = clip ?: Unclipped
    )
  }
}
