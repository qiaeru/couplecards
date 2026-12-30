package com.qiaeru.couplecards.ui.draw

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.textFor
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.common.AppIcon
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
  onPlayed: (Card) -> Unit,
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

  // No card to show: it was played or banned, or the partner has just banned
  // the last one of the pile. When Android closed the app in the background and
  // restored this screen, the revealed card comes back instead.
  LaunchedEffect(currentCard == null) {
    if (currentCard == null && revealedId?.let(viewModel::resumeDraw) != true) onExit()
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

  // The choice made for the card of this draw. The card first leaves the stage
  // its own way, and only then is the choice written.
  var exit by remember(draws) { mutableStateOf<CardExit?>(null) }
  // Skips in a row: each one sounds a note higher.
  var skips by remember { mutableIntStateOf(0) }

  fun choose(choice: CardExit) {
    if (exit != null || currentCard == null) return
    exit = choice
    actionsShown = false
    vibrate(
      when (choice) {
        CardExit.SKIP -> Haptic.SKIP
        CardExit.PLAY -> Haptic.ACCEPT
        CardExit.BAN -> Haptic.BAN
      }
    )
    if (settings.sounds) {
      when (choice) {
        CardExit.SKIP -> Sounds.skipped(skips)
        CardExit.PLAY -> Sounds.accepted()
        CardExit.BAN -> Sounds.ban()
      }
    }
  }

  fun settle(choice: CardExit) {
    when (choice) {
      CardExit.SKIP -> {
        skips++
        revealedId = null
        viewModel.skip()
      }
      // Leaves right away: leaving later would close the message that offers to
      // undo the ban.
      CardExit.PLAY -> if (viewModel.playCurrent()) {
        onPlayed(card)
        onExit()
      }
      CardExit.BAN -> if (viewModel.banCurrent()) onExit()
    }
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
        // Off the swipes on purpose: people swipe left to see another card, not
        // to lose this one.
        corner = {
          if (actionsShown) {
            FilledIconButton(
              onClick = { choose(CardExit.BAN) },
              colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.error
              )
            ) { AppIcon(R.drawable.ic_ban, stringResource(R.string.draw_action_ban), 20.dp) }
          }
        },
        exit = exit,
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
        onSwipe = ::choose,
        onGone = ::settle
      )
    } }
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
          LeavingActions(actionsShown) {
            DrawActions(Modifier, pile, stacked = true, compact = true, onChoose = ::choose)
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
      stage(Modifier.padding(bottom = if (largeFont) 104.dp else if (compact) 40.dp else 56.dp))
      LeavingActions(actionsShown, Modifier.align(Alignment.BottomCenter)) {
        DrawActions(
          modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = if (compact) 12.dp else 20.dp),
          pile = pile,
          stacked = largeFont,
          compact = compact || largeFont,
          onChoose = ::choose
        )
      }
    }
  }
}

/** Shows the buttons at once, since they spring in by themselves, and drops them out of the way after a choice. */
@Composable
private fun LeavingActions(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val motion = MaterialTheme.motionScheme
  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter = EnterTransition.None,
    exit = slideOutVertically(motion.fastSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec())
  ) { content() }
}

/** The two verdicts, springing up from the bottom one after the other, on the side their swipe goes. */
@Composable
private fun DrawActions(
  modifier: Modifier,
  pile: Pile,
  stacked: Boolean,
  compact: Boolean,
  onChoose: (CardExit) -> Unit
) {
  val scheme = MaterialTheme.colorScheme
  val colors = pileColors(pile)
  val height = if (compact) ButtonDefaults.MinHeight else ButtonDefaults.MediumContainerHeight
  val skip: @Composable (Modifier) -> Unit = {
    BigButton(
      stringResource(R.string.draw_action_skip), R.drawable.ic_redraw, { onChoose(CardExit.SKIP) }, it.springIn(0), height,
      ButtonDefaults.buttonColors(containerColor = scheme.surfaceContainerLowest, contentColor = scheme.onSurface)
    )
  }
  val play: @Composable (Modifier) -> Unit = {
    BigButton(
      stringResource(R.string.draw_action_play), R.drawable.ic_check, { onChoose(CardExit.PLAY) }, it.springIn(1), height,
      ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
    )
  }
  val room = modifier.widthIn(max = 480.dp).fillMaxWidth()
  if (stacked) {
    Column(room, verticalArrangement = Arrangement.spacedBy(8.dp)) {
      play(Modifier.fillMaxWidth())
      skip(Modifier.fillMaxWidth())
    }
  } else {
    Row(room, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      skip(Modifier.weight(1f))
      play(Modifier.weight(1f))
    }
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
