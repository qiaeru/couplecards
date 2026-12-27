package com.qiaeru.couplecards.ui.draw

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.textFor
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.common.BigButton
import com.qiaeru.couplecards.ui.common.HeightClass
import com.qiaeru.couplecards.ui.common.Logo
import com.qiaeru.couplecards.ui.common.PileClip
import com.qiaeru.couplecards.ui.common.cardLanguage
import com.qiaeru.couplecards.ui.common.heightClass
import com.qiaeru.couplecards.ui.common.isShortLandscape
import com.qiaeru.couplecards.ui.common.pileKey
import com.qiaeru.couplecards.ui.common.sharedContainer
import com.qiaeru.couplecards.ui.feedback.Haptic
import com.qiaeru.couplecards.ui.feedback.Haptics
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.feedback.Sounds
import com.qiaeru.couplecards.ui.pileLabel
import com.qiaeru.couplecards.ui.theme.pileColors
import kotlinx.coroutines.delay

private const val INACTIVITY_MS = 30 * 60 * 1000L

@Composable
fun DrawScreen(
  pile: Pile,
  viewModel: GameViewModel,
  onExit: () -> Unit,
  onInactive: () -> Unit
) {
  val currentCard by viewModel.currentCard.collectAsStateWithLifecycle()
  val draws by viewModel.draws.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val settings = uiState.playerState.settings

  // The card whose reveal has played to the end, so a rotation does not replay it.
  var revealedId by rememberSaveable { mutableStateOf<String?>(null) }
  var actionsShown by remember { mutableStateOf(false) }

  DisposableEffect(view) {
    view.keepScreenOn = true
    onDispose { view.keepScreenOn = false }
  }

  // Back to Home after 30 minutes without a touch. The count
  // only runs while the app is in the foreground, and restarts on return.
  // A plain holder, not Compose state: a touch must not recompose the screen.
  val lastTouch = remember { longArrayOf(0L) }
  val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
  val foreground = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
  val currentOnInactive by rememberUpdatedState(onInactive)
  LaunchedEffect(foreground) {
    if (!foreground) return@LaunchedEffect
    lastTouch[0] = SystemClock.uptimeMillis()
    while (true) {
      val left = lastTouch[0] + INACTIVITY_MS - SystemClock.uptimeMillis()
      if (left <= 0) break
      delay(left)
    }
    currentOnInactive()
  }

  // A process death can restore this screen without a card to show.
  LaunchedEffect(Unit) {
    if (viewModel.currentCard.value == null) {
      onExit()
    }
  }

  // The card is let go before the screen leaves: keep showing it meanwhile.
  var lastCard by remember { mutableStateOf(currentCard) }
  LaunchedEffect(currentCard) {
    if (currentCard == null) Sounds.stopCharge() else lastCard = currentCard
  }
  val card = currentCard ?: lastCard ?: return
  val landscape = isShortLandscape()
  val compact = heightClass() != HeightClass.REGULAR
  val text = card.textFor(cardLanguage())

  fun vibrate(haptic: Haptic) {
    if (settings.vibrations) Haptics.play(context, haptic)
  }

  // Both ignore a second tap while the screen is leaving.
  fun ban() {
    if (!viewModel.banCurrent()) return
    vibrate(Haptic.BAN)
    if (settings.sounds) Sounds.ban()
    onExit()
  }

  fun returnCard() {
    if (!viewModel.returnCurrent()) return
    vibrate(Haptic.RETURN)
    if (settings.sounds) Sounds.returned()
    onExit()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .sharedContainer(pileKey(pile), PileClip)
      .background(pileColors(pile).container)
      // Watches every touch without consuming it, so the card keeps its gestures.
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            lastTouch[0] = SystemClock.uptimeMillis()
          }
        }
      }
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    // A new draw restarts the stage, even when it hands back the same card,
    // and cancels a swipe-out still flying from the previous one.
    val stage: @Composable (Modifier) -> Unit = { stageModifier -> key(draws) {
      CardStage(
        card = card,
        label = pileLabel(pile),
        text = text,
        animateReveal = revealedId != card.id,
        swipeEnabled = true,
        modifier = stageModifier,
        onRevealStart = {
          actionsShown = false
          if (settings.sounds) Sounds.draw()
        },
        onCharge = { if (settings.sounds) Sounds.charge() },
        onLanded = {
          vibrate(Haptic.REVEAL)
          if (settings.sounds) Sounds.reveal(card.foil)
        },
        onRevealed = {
          revealedId = card.id
          actionsShown = true
        },
        onSwipeThreshold = { vibrate(Haptic.SWIPE_THRESHOLD) },
        onSwipeCommit = { actionsShown = false },
        onSwipe = { direction -> if (direction > 0) returnCard() else ban() }
      )
    } }
    val onRedraw = {
      actionsShown = false
      revealedId = null
      vibrate(Haptic.REDRAW)
      if (settings.sounds) Sounds.redraw()
      viewModel.redraw()
    }
    if (landscape) {
      // The card takes the height and the buttons stack beside it; the
      // wordmark is left out.
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp)
      ) {
        stage(Modifier.weight(1f))
        Box(Modifier.width(260.dp)) {
          if (actionsShown) {
            DrawActions(Modifier, pile, stacked = true, compact = true, onBan = ::ban, onReturn = ::returnCard, onRedraw = onRedraw)
          }
        }
      }
    } else {
      Logo(
        // Above the big shape, which can reach it as the card charges.
        modifier = Modifier
          .zIndex(1f)
          .align(Alignment.TopCenter)
          .padding(top = if (compact) 12.dp else 20.dp),
        style = MaterialTheme.typography.titleLargeEmphasized,
        color = pileColors(pile).onContainer
      )
      // The buttons at the bottom take more room than the logo at the top:
      // lift the card back to the middle of the free space.
      // With a large font each button takes a row of its own.
      val largeFont = LocalDensity.current.fontScale >= 1.5f
      stage(Modifier.padding(bottom = if (largeFont) 200.dp else if (compact) 72.dp else 104.dp))
      if (actionsShown) {
        DrawActions(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(start = 16.dp, end = 16.dp, bottom = if (compact) 12.dp else 20.dp),
          pile = pile,
          stacked = largeFont,
          compact = compact || largeFont,
          onBan = ::ban,
          onReturn = ::returnCard,
          onRedraw = onRedraw
        )
      }
    }
  }
}

/** The three verdicts, springing up from the bottom one after the other. */
@Composable
private fun DrawActions(
  modifier: Modifier,
  pile: Pile,
  stacked: Boolean,
  compact: Boolean,
  onBan: () -> Unit,
  onReturn: () -> Unit,
  onRedraw: () -> Unit
) {
  val scheme = MaterialTheme.colorScheme
  val colors = pileColors(pile)
  val height = if (compact) ButtonDefaults.MinHeight else ButtonDefaults.MediumContainerHeight
  val gap = 8.dp
  val ban: @Composable (Modifier) -> Unit = {
    BigButton(
      stringResource(R.string.draw_action_ban), R.drawable.ic_ban, onBan, it, height,
      ButtonDefaults.buttonColors(containerColor = scheme.surfaceContainerLowest, contentColor = scheme.error)
    )
  }
  val giveBack: @Composable (Modifier) -> Unit = {
    BigButton(
      stringResource(R.string.draw_action_return), R.drawable.ic_return, onReturn, it, height,
      ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
    )
  }
  val redraw: @Composable (Modifier) -> Unit = {
    BigButton(
      stringResource(R.string.draw_action_redraw), R.drawable.ic_redraw, onRedraw, it, height,
      ButtonDefaults.buttonColors(containerColor = lerp(colors.container, colors.accent, 0.16f), contentColor = colors.onContainer)
    )
  }
  Column(
    modifier = modifier.widthIn(max = 480.dp).fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(gap)
  ) {
    if (stacked) {
      ban(Modifier.fillMaxWidth().springIn(0))
      giveBack(Modifier.fillMaxWidth().springIn(1))
    } else {
      Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
        // As wide as its label, which is a single word in some languages and must not break.
        ban(Modifier.widthIn(min = 136.dp).width(IntrinsicSize.Max).fillMaxHeight().springIn(0))
        giveBack(Modifier.weight(1f).fillMaxHeight().springIn(1))
      }
    }
    redraw(Modifier.fillMaxWidth().springIn(2))
  }
}

/** Springs up into place on first composition, [index] steps after the first. */
@Composable
private fun Modifier.springIn(index: Int): Modifier {
  val reduced = LocalReducedMotion.current
  val progress = remember { Animatable(if (reduced) 1f else 0f) }
  LaunchedEffect(Unit) {
    delay(index * 60L)
    progress.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 420f))
  }
  return graphicsLayer {
    val p = progress.value
    alpha = p.coerceIn(0f, 1f)
    translationY = (1f - p) * 72.dp.toPx()
  }
}
