package com.qiaeru.couplecards.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.qiaeru.couplecards.AppContainer
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.draw.PileCount
import com.qiaeru.couplecards.draw.drawCard
import com.qiaeru.couplecards.draw.pileCounts
import com.qiaeru.couplecards.draw.recentCardIds
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.PaletteChoice
import com.qiaeru.couplecards.state.PlayerState
import com.qiaeru.couplecards.state.PlayerStateRepository
import com.qiaeru.couplecards.state.Settings
import com.qiaeru.couplecards.state.ThemeMode
import com.qiaeru.couplecards.ui.collection.CollectionFilter
import com.qiaeru.couplecards.ui.history.HistoryFilter
import kotlin.random.Random
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A drawn card was banned, which can be undone. */
data class DrawBan(val cardId: String, val entryId: String)

class GameViewModel(
  private val deck: List<Card>,
  private val repository: PlayerStateRepository,
  private val random: Random = Random.Default
) : ViewModel() {

  data class GameUiState(
    val cards: List<Card>,
    val cardsById: Map<String, Card>,
    val playerState: PlayerState,
    val loaded: Boolean
  ) {
    val bannedIds: Set<String> get() = playerState.bans.keys
    val pileCounts: Map<Pile, PileCount> by lazy { pileCounts(cards, bannedIds) }
  }

  // The deck never changes, so its index is built once for every state.
  private val cardsById = deck.associateBy { it.id }

  // Null until the stored state has been read once: drawing from an empty
  // default state could hand out a banned card right after launch.
  private val latestState = MutableStateFlow<PlayerState?>(null)
  private val banChannel = Channel<DrawBan>(Channel.UNLIMITED)

  private val mutableCurrentCard = MutableStateFlow<Card?>(null)
  val currentCard: StateFlow<Card?> = mutableCurrentCard

  // Counts the draws: a skip in a pile down to its recent cards can hand
  // back the card on screen, which currentCard alone would not signal.
  private val mutableDraws = MutableStateFlow(0)
  val draws: StateFlow<Int> = mutableDraws

  // Kept here so the filters survive leaving a tab and coming back.
  private val mutableHistoryFilter = MutableStateFlow(HistoryFilter.ALL)
  val historyFilter: StateFlow<HistoryFilter> = mutableHistoryFilter

  private val mutableCollectionFilter = MutableStateFlow(CollectionFilter.ALL)
  val collectionFilter: StateFlow<CollectionFilter> = mutableCollectionFilter

  val drawBans: Flow<DrawBan> = banChannel.receiveAsFlow()

  val uiState: StateFlow<GameUiState> = latestState
    .map { uiStateFor(it) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = uiStateFor(null)
    )

  private fun uiStateFor(state: PlayerState?) =
    GameUiState(cards = deck, cardsById = cardsById, playerState = state ?: PlayerState(), loaded = state != null)

  init {
    viewModelScope.launch {
      repository.state.collect { latestState.value = it }
    }
  }

  fun startDraw(pile: Pile): Boolean {
    val state = latestState.value ?: return false
    return drawFrom(state, pile)
  }

  /** Puts back the card on screen when Android closed the app. False once this run of the app has drawn a card. */
  fun resumeDraw(cardId: String): Boolean {
    if (mutableDraws.value > 0) return false
    mutableCurrentCard.value = cardsById[cardId] ?: return false
    mutableDraws.value++
    return true
  }

  private fun drawFrom(state: PlayerState, pile: Pile): Boolean {
    val recentIds = recentCardIds(pile, state.history, cardsById)
    val card = drawCard(pile, deck, state.bans.keys, recentIds, random) ?: return false
    mutableCurrentCard.value = card
    mutableDraws.value++
    return true
  }

  // Set from the choice to skip until the new card is drawn. The card on
  // screen has then been put back already: no other verdict may touch it.
  private var skipping = false

  /** False when there is no card to decide on, or its fate is already sealed. */
  fun playCurrent(): Boolean {
    val card = takeCurrent() ?: return false
    viewModelScope.launch {
      repository.addHistory(card.id, HistoryAction.PLAYED)
    }
    return true
  }

  /** Same result as [playCurrent]. */
  fun banCurrent(): Boolean {
    val card = takeCurrent() ?: return false
    viewModelScope.launch {
      val entry = repository.banDrawn(card.id)
      banChannel.trySend(DrawBan(card.id, entry.id))
    }
    return true
  }

  private fun takeCurrent(): Card? {
    if (skipping) return null
    return mutableCurrentCard.value.also { mutableCurrentCard.value = null }
  }

  /** Puts the card back in its pile and draws another one. */
  fun skip() {
    val card = mutableCurrentCard.value ?: return
    if (skipping) return
    skipping = true
    val draw = mutableDraws.value
    viewModelScope.launch {
      repository.addHistory(card.id, HistoryAction.SKIPPED)
      // Read the store again rather than latestState, which may not have seen
      // the entry just written: the skipped card must count as recent. The
      // current card stays on screen until the replacement is drawn.
      val state = repository.state.first()
      skipping = false
      // Back may have left the draw meanwhile: a card drawn now would have no
      // screen, and Home would wait for it forever. A new draw may even have
      // started, on the same card: the count tells.
      if (mutableCurrentCard.value === card && mutableDraws.value == draw) {
        // The partner may have banned every other card meanwhile.
        if (!drawFrom(state, card.pile)) mutableCurrentCard.value = null
      }
    }
  }

  fun undoBan(event: DrawBan) {
    viewModelScope.launch {
      repository.undoBanDrawn(event.cardId, event.entryId)
    }
  }

  fun clearCurrentCard() {
    mutableCurrentCard.value = null
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    mutableHistoryFilter.value = filter
  }

  fun setCollectionFilter(filter: CollectionFilter) {
    mutableCollectionFilter.value = filter
  }

  fun setVibrations(enabled: Boolean) = updateSettings { it.copy(vibrations = enabled) }

  fun setSounds(enabled: Boolean) = updateSettings { it.copy(sounds = enabled) }

  fun setTheme(theme: ThemeMode) = updateSettings { it.copy(theme = theme) }

  fun setPalette(palette: PaletteChoice) = updateSettings { it.copy(palette = palette) }

  fun markTutorialSeen() = updateSettings { it.copy(tutorialSeen = true) }

  private fun updateSettings(change: (Settings) -> Settings) {
    viewModelScope.launch { repository.updateSettings(change) }
  }

  fun resetData() {
    viewModelScope.launch {
      repository.resetData()
    }
  }

  // Preview ban and restore never write a history entry: no card was drawn.
  fun banCard(cardId: String) {
    viewModelScope.launch {
      repository.ban(cardId)
    }
  }

  fun unbanCard(cardId: String) {
    viewModelScope.launch {
      repository.unban(cardId)
    }
  }

  class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      require(modelClass.isAssignableFrom(GameViewModel::class.java)) {
        "Cannot create a $modelClass from the app container"
      }
      @Suppress("UNCHECKED_CAST")
      return GameViewModel(container.deck, container.playerStateRepository) as T
    }
  }
}
