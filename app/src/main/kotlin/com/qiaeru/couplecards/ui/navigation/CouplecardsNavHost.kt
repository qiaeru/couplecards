package com.qiaeru.couplecards.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.sync.PartnerSync
import com.qiaeru.couplecards.sync.SyncStatus
import com.qiaeru.couplecards.ui.DrawBan
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.collection.CollectionFilter
import com.qiaeru.couplecards.ui.collection.CollectionScreen
import com.qiaeru.couplecards.ui.common.LocalScreenPadding
import com.qiaeru.couplecards.ui.common.LocalSharedTransition
import com.qiaeru.couplecards.ui.common.Toast
import com.qiaeru.couplecards.ui.common.isShortLandscape
import com.qiaeru.couplecards.ui.draw.Celebration
import com.qiaeru.couplecards.ui.draw.DrawScreen
import com.qiaeru.couplecards.ui.history.HistoryScreen
import com.qiaeru.couplecards.ui.home.HomeScreen
import com.qiaeru.couplecards.ui.preview.PreviewScreen
import com.qiaeru.couplecards.ui.settings.SettingsScreen
import com.qiaeru.couplecards.ui.tutorial.ProvideTutorialTargets
import com.qiaeru.couplecards.ui.tutorial.TutorialOverlay
import com.qiaeru.couplecards.ui.tutorial.TutorialTargets
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun CouplecardsNavHost(viewModel: GameViewModel, sync: PartnerSync, onSystemBars: (light: Boolean) -> Unit = {}) {
  val backStack = rememberNavBackStack(Home)
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val accessibility = LocalAccessibilityManager.current

  // Resolved at composition time so the snackbars never read stale strings.
  val bannedMessage = stringResource(R.string.draw_toast_banned)
  val undoActionLabel = stringResource(R.string.common_undo)
  val emptyPileMessage = stringResource(R.string.draw_toast_empty)
  val resetDataMessage = stringResource(R.string.settings_resetData_toast)

  val inactivityMessage = stringResource(R.string.draw_inactivity)

  // A plain toast stays long enough to be read, longer still when the user asked
  // Android for more time. One with an action stays until it is tapped or closed.
  // A new toast replaces the one on screen instead of queuing behind it, so a
  // quick run of draws never leaves a backlog of stale undo offers.
  fun showToast(message: String, actionLabel: String? = null, onClosed: () -> Unit = {}, onAction: () -> Unit = {}) {
    snackbarHostState.currentSnackbarData?.dismiss()
    scope.launch {
      val timer = if (actionLabel == null) {
        launch {
          val time = 1_000L + 50 * message.length
          delay(accessibility?.calculateRecommendedTimeoutMillis(time, containsText = true) ?: time)
          snackbarHostState.currentSnackbarData?.takeIf { it.visuals.message == message }?.dismiss()
        }
      } else {
        null
      }
      val result = snackbarHostState.showSnackbar(
        message = message,
        actionLabel = actionLabel,
        withDismissAction = actionLabel != null,
        duration = SnackbarDuration.Indefinite
      )
      timer?.cancel()
      onClosed()
      if (result == SnackbarResult.ActionPerformed) onAction()
    }
  }

  // The ban the toast on screen offers to undo, as card id and history entry
  // id (empty from a preview). Saved, so a rotation brings the offer back.
  var pendingUndo by rememberSaveable { mutableStateOf<List<String>?>(null) }
  fun offerUndo(message: String, cardId: String, entryId: String = "") {
    val offer = listOf(message, cardId, entryId)
    showToast(message, undoActionLabel, onClosed = { if (pendingUndo == offer) pendingUndo = null }) {
      if (entryId.isEmpty()) viewModel.unbanCard(cardId) else viewModel.undoBan(DrawBan(cardId, entryId))
    }
    pendingUndo = offer
  }
  LaunchedEffect(Unit) {
    pendingUndo?.let { (message, cardId, entryId) -> offerUndo(message, cardId, entryId) }
  }

  // Collected here rather than in the Draw screen so the toast outlives it.
  LaunchedEffect(viewModel, bannedMessage, undoActionLabel) {
    viewModel.drawBans.collect { offerUndo(bannedMessage, it.cardId, it.entryId) }
  }

  // The card the couple has just chosen to play, while its send-off lasts.
  var played by remember { mutableStateOf<Card?>(null) }

  // Leaving a screen dismisses its message.
  // The ban toast is not caught by it: it arrives once the store is written,
  // after the draw screen has left.
  fun dismissToast() {
    snackbarHostState.currentSnackbarData?.dismiss()
  }

  fun switchTab(key: NavKey) {
    dismissToast()
    backStack.clear()
    backStack.add(Home)
    backStack.add(key)
  }

  // A double tap on a tile must not stack the same card twice.
  fun openPreview(cardId: String) {
    if (backStack.lastOrNull() !is Preview) backStack.add(Preview(cardId))
  }

  // Leaves [key] only if it is still on top: a second tap on a closing
  // screen must not pop the one under it.
  fun leave(key: NavKey) {
    if (backStack.lastOrNull() == key) {
      dismissToast()
      backStack.removeLastOrNull()
    }
  }

  fun popToHome() {
    dismissToast()
    while (backStack.lastOrNull() != null && backStack.last() != Home) {
      backStack.removeLastOrNull()
    }
  }

  val current = backStack.lastOrNull()

  // Good news once per visit: the partner's phone was found. Not during a draw,
  // nor in Settings, which already says so.
  val syncStatus by sync.status.collectAsStateWithLifecycle()
  val partner by sync.partner.collectAsStateWithLifecycle()
  val syncedMessage = stringResource(R.string.sync_connected, partner?.name.orEmpty())
  var greeted by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(syncStatus) {
    if (syncStatus != SyncStatus.CONNECTED || greeted) return@LaunchedEffect
    greeted = true
    if (backStack.lastOrNull().let { it !is Draw && it !is Settings }) showToast(syncedMessage)
  }

  // The guided tour over Home, shown once on the first launch and again
  // from Settings.
  var tutorialOpen by rememberSaveable { mutableStateOf(false) }
  fun openTutorial() {
    dismissToast()
    popToHome()
    tutorialOpen = true
  }
  // Collecting the whole state here would recompose the host on every player
  // state write, so only the one Boolean the tutorial needs comes through.
  val tutorialDue by remember(viewModel) {
    viewModel.uiState
      .map { it.loaded && !it.playerState.settings.tutorialSeen }
      .distinctUntilChanged()
  }.collectAsStateWithLifecycle(initialValue = false)
  LaunchedEffect(tutorialDue) {
    if (tutorialDue) tutorialOpen = true
  }
  val targets = remember { TutorialTargets() }
  // The draw and preview screens hide the navigation and keep their buttons
  // at the bottom, so their toasts show at the top.
  val onStage = current is Draw || current is Preview

  val tabs = listOf(
    NavTab(stringResource(R.string.nav_home), R.drawable.ic_nav_home, current == Home) {
      dismissToast()
      popToHome()
    },
    NavTab(stringResource(R.string.collection_title), R.drawable.ic_nav_collection, current == Collection) {
      switchTab(Collection)
    },
    NavTab(stringResource(R.string.history_title), R.drawable.ic_nav_history, current is History) { switchTab(History) },
    NavTab(stringResource(R.string.settings_title), R.drawable.ic_nav_settings, current is Settings) {
      switchTab(Settings)
    }
  )
  // A phone on its side keeps its height for the content: the tabs move to
  // the left edge.
  val sideNav = isShortLandscape()
  val lightBars = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  LaunchedEffect(lightBars) { onSystemBars(lightBars) }

  val motion = MaterialTheme.motionScheme
  val direction = LocalLayoutDirection.current
  val bars = WindowInsets.safeDrawing.asPaddingValues()
  // The same with and without the navigation on screen: a tab must not move
  // while a draw opens over it.
  val screenPadding = PaddingValues(
    start = bars.calculateStartPadding(direction) + if (sideNav) SideNavWidth else 0.dp,
    top = bars.calculateTopPadding(),
    end = bars.calculateEndPadding(direction),
    bottom = bars.calculateBottomPadding() + if (sideNav) 0.dp else NavClearance
  )

  ProvideTutorialTargets(targets) {
    SharedTransitionLayout(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
      CompositionLocalProvider(
        LocalSharedTransition provides this,
        LocalScreenPadding provides screenPadding,
        LocalContentColor provides MaterialTheme.colorScheme.onSurface
      ) {
        Box(Modifier.fillMaxSize()) {
          // The tour covers the screen: neither TalkBack nor a keyboard must
          // wander behind it.
          val behindTour = if (tutorialOpen && current == Home) {
            Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
          } else {
            Modifier
          }
          NavDisplay(
            backStack = backStack,
            onBack = {
              dismissToast()
              // Back leaves a draw without any decision: no history, no ban.
              if (backStack.lastOrNull() is Draw) viewModel.clearCurrentCard()
              backStack.removeLastOrNull()
            },
            modifier = Modifier.fillMaxSize().then(behindTour),
            transitionSpec = { screenEnter(motion) togetherWith fadeOut(motion.defaultEffectsSpec()) },
            popTransitionSpec = { screenEnter(motion) togetherWith fadeOut(motion.defaultEffectsSpec()) },
            // The Back swipe follows the finger through the same transition: by
            // default, the whole screen shrinks on top of the one below.
            predictivePopTransitionSpec = { screenEnter(motion) togetherWith fadeOut(motion.defaultEffectsSpec()) },
            entryProvider = entryProvider {
              entry<Home> {
                HomeScreen(
                  viewModel = viewModel,
                  onOpenDraw = { pile ->
                    dismissToast()
                    backStack.add(Draw(pile))
                  },
                  onOpenBannedCollection = {
                    dismissToast()
                    viewModel.setCollectionFilter(CollectionFilter.BANNED)
                    if (backStack.lastOrNull() == Home) backStack.add(Collection)
                  },
                  onEmptyPile = { showToast(emptyPileMessage) }
                )
              }
              entry<Draw> { key ->
                DrawScreen(
                  pile = key.pile,
                  viewModel = viewModel,
                  onPlayed = { played = it },
                  onExit = { leave(key) },
                  onInactive = {
                    viewModel.clearCurrentCard()
                    popToHome()
                    showToast(inactivityMessage)
                  }
                )
              }
              entry<Collection> {
                CollectionScreen(
                  viewModel = viewModel,
                  onOpenPreview = ::openPreview
                )
              }
              entry<History> {
                HistoryScreen(
                  viewModel = viewModel,
                  onOpenPreview = ::openPreview
                )
              }
              entry<Preview> { key ->
                PreviewScreen(
                  cardId = key.cardId,
                  viewModel = viewModel,
                  onExit = { leave(key) },
                  onToast = { message, undoBan ->
                    if (undoBan) offerUndo(message, key.cardId) else showToast(message)
                  }
                )
              }
              entry<Settings> {
                SettingsScreen(
                  viewModel = viewModel,
                  sync = sync,
                  onReplayTutorial = { openTutorial() },
                  onResetData = {
                    viewModel.resetData()
                    showToast(resetDataMessage)
                  }
                )
              }
            }
          )
          AnimatedVisibility(
            visible = !onStage && !sideNav,
            modifier = behindTour
              .align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(bottom = 12.dp),
            enter = slideInVertically(motion.defaultSpatialSpec()) { it * 2 },
            exit = slideOutVertically(motion.fastSpatialSpec()) { it * 2 }
          ) {
            FloatingNav(tabs)
          }
          AnimatedVisibility(
            visible = !onStage && sideNav,
            modifier = behindTour.align(Alignment.CenterStart),
            enter = slideInHorizontally(motion.defaultSpatialSpec()) { if (direction == LayoutDirection.Ltr) -it else it },
            exit = slideOutHorizontally(motion.fastSpatialSpec()) { if (direction == LayoutDirection.Ltr) -it else it }
          ) {
            SideNav(tabs)
          }
          SnackbarHost(
            snackbarHostState,
            if (onStage) {
              Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 12.dp)
            } else {
              Modifier.align(Alignment.BottomCenter).padding(bottom = screenPadding.calculateBottomPadding())
            }
          ) { Toast(it) }
          if (tutorialOpen && current == Home) {
            TutorialOverlay(onFinish = {
              tutorialOpen = false
              if (!viewModel.uiState.value.playerState.settings.tutorialSeen) viewModel.markTutorialSeen()
            })
          }
        }
      }
    }
    // Over the shared elements too: the pile shrinks back to Home behind it.
    played?.let { card -> Celebration(card, onDone = { played = null }) }
  }
}

/** The floating navigation with its margins: what a tab must leave free below. */
private val NavClearance = 88.dp

/** The width Material gives a collapsed rail. */
private val SideNavWidth = 96.dp

private fun screenEnter(motion: MotionScheme) =
  fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.94f)
