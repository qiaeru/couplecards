package com.qiaeru.couplecards.ui

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.CardText
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.PlayerState
import com.qiaeru.couplecards.state.PlayerStateRepository
import com.qiaeru.couplecards.state.PlayerStateSerializer
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

  @get:Rule
  val temporaryFolder = TemporaryFolder()

  private val deck = listOf(
    card("home-a", Pile.HOME),
    card("home-b", Pile.HOME),
    card("home-c", Pile.HOME),
    card("outdoor-a", Pile.OUTDOOR)
  )

  private lateinit var repository: PlayerStateRepository

  @Before
  fun setUp() {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    repository = repository()
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun startDrawOnAPileWithoutCardsReturnsFalse() {
    val viewModel = viewModel(deck = deck.filter { it.pile == Pile.HOME })

    assertFalse(viewModel.startDraw(Pile.OUTDOOR))
    assertNull(viewModel.currentCard.value)
  }

  @Test
  fun startDrawOnAFullyBannedPileReturnsFalse() = runTest {
    val viewModel = viewModel()
    deck.filter { it.pile == Pile.HOME }.forEach { repository.ban(it.id) }

    assertFalse(viewModel.startDraw(Pile.HOME))
    assertNull(viewModel.currentCard.value)
  }

  @Test
  fun playCurrentWritesHistory() = runTest {
    val viewModel = viewModel()
    assertTrue(viewModel.startDraw(Pile.HOME))
    val drawn = requireNotNull(viewModel.currentCard.value)

    viewModel.playCurrent()

    assertNull(viewModel.currentCard.value)
    val entry = repository.state.first().history.single()
    assertEquals(drawn.id, entry.cardId)
    assertEquals(HistoryAction.PLAYED, entry.action)
  }

  @Test
  fun banCurrentBansWritesHistoryAndOffersToUndo() = runTest {
    val viewModel = viewModel()
    assertTrue(viewModel.startDraw(Pile.HOME))
    val drawn = requireNotNull(viewModel.currentCard.value)

    viewModel.banCurrent()

    assertNull(viewModel.currentCard.value)
    val state = repository.state.first()
    assertTrue(drawn.id in state.bans)
    val entry = state.history.single()
    assertEquals(drawn.id, entry.cardId)
    assertEquals(HistoryAction.BANNED, entry.action)
    assertEquals(DrawBan(drawn.id, entry.id), viewModel.drawBans.first())

    viewModel.undoBan(DrawBan(drawn.id, entry.id))
    val restored = repository.state.first()
    assertTrue(restored.bans.isEmpty())
    assertTrue(restored.history.isEmpty())
  }

  @Test
  fun skipWritesHistoryAndDrawsANewCardFromTheSamePile() = runTest {
    val viewModel = viewModel()
    assertTrue(viewModel.startDraw(Pile.HOME))
    val first = requireNotNull(viewModel.currentCard.value)

    viewModel.skip()

    val entry = repository.state.first().history.single()
    assertEquals(first.id, entry.cardId)
    assertEquals(HistoryAction.SKIPPED, entry.action)
    val second = requireNotNull(viewModel.currentCard.value)
    assertEquals(Pile.HOME, second.pile)
    // The skipped card is left out of the next draw while the pile has others.
    assertNotEquals(first.id, second.id)
  }

  @Test
  fun skipNeverRepeatsTheSkippedCardWhenThePileHasAnother() = runTest {
    val twoCards = listOf(card("home-a", Pile.HOME), card("home-b", Pile.HOME))
    repeat(50) { seed ->
      repository.resetData()
      val viewModel = viewModel(deck = twoCards, random = Random(seed))
      assertTrue(viewModel.startDraw(Pile.HOME))
      val first = requireNotNull(viewModel.currentCard.value)

      viewModel.skip()

      assertNotEquals("seed $seed", first.id, viewModel.currentCard.value?.id)
    }
  }

  @Test
  fun skipOfTheOnlyCardLeftCountsAsANewDraw() = runTest {
    val viewModel = viewModel(deck = listOf(card("home-a", Pile.HOME)))
    assertTrue(viewModel.startDraw(Pile.HOME))
    val drawsBefore = viewModel.draws.value

    viewModel.skip()

    // Same card back: only the draw count tells the screen to replay it.
    assertEquals("home-a", viewModel.currentCard.value?.id)
    assertEquals(drawsBefore + 1, viewModel.draws.value)
  }

  @Test
  fun leavingDuringASkipLeavesNoCardBehind() = runTest {
    val store = GatedStore()
    val viewModel = GameViewModel(deck, PlayerStateRepository(store), Random(42))
    assertTrue(viewModel.startDraw(Pile.HOME))

    viewModel.skip()
    viewModel.clearCurrentCard()
    store.gate.complete(Unit)

    assertNull(viewModel.currentCard.value)
    assertTrue(viewModel.startDraw(Pile.HOME))
  }

  @Test
  fun leavingASkipForANewDrawOfTheSameCardDrawsOnce() = runTest {
    val store = GatedStore()
    val viewModel = GameViewModel(listOf(card("home-a", Pile.HOME)), PlayerStateRepository(store), Random(42))
    assertTrue(viewModel.startDraw(Pile.HOME))
    viewModel.skip()
    viewModel.clearCurrentCard()
    assertTrue(viewModel.startDraw(Pile.HOME))
    val drawsBefore = viewModel.draws.value

    store.gate.complete(Unit)

    assertEquals(drawsBefore, viewModel.draws.value)
  }

  @Test
  fun aSkipInFlightIgnoresEveryOtherVerdict() = runTest {
    val store = GatedStore()
    val viewModel = GameViewModel(deck, PlayerStateRepository(store), Random(42))
    assertTrue(viewModel.startDraw(Pile.HOME))
    val drawsBefore = viewModel.draws.value

    viewModel.skip()
    viewModel.skip()
    assertFalse(viewModel.banCurrent())
    assertFalse(viewModel.playCurrent())
    store.gate.complete(Unit)

    assertEquals(1, store.data.value.history.size)
    assertTrue(store.data.value.bans.isEmpty())
    assertEquals(drawsBefore + 1, viewModel.draws.value)
    assertTrue(viewModel.playCurrent())
  }

  @Test
  fun aRestoredScreenGetsItsCardBack() = runTest {
    val viewModel = viewModel()

    assertFalse(viewModel.resumeDraw("gone"))
    assertTrue(viewModel.resumeDraw("home-a"))
    assertEquals("home-a", viewModel.currentCard.value?.id)

    assertTrue(viewModel.playCurrent())
    assertFalse(viewModel.resumeDraw("home-a"))
    assertNull(viewModel.currentCard.value)
    assertEquals(1, repository.state.first().history.size)
  }

  @Test
  fun banCardBansWithoutWritingHistory() = runTest {
    val viewModel = viewModel()

    viewModel.banCard("home-a")

    val state = repository.state.first()
    assertTrue("home-a" in state.bans)
    assertTrue(state.history.isEmpty())
  }

  @Test
  fun unbanCardRestoresWithoutWritingHistory() = runTest {
    val viewModel = viewModel()
    viewModel.banCard("home-a")

    viewModel.unbanCard("home-a")

    val state = repository.state.first()
    assertTrue(state.bans.isEmpty())
    assertTrue(state.history.isEmpty())
  }

  @Test
  fun setVibrationsUpdatesTheSettings() = runTest {
    val viewModel = viewModel()

    viewModel.setVibrations(false)

    assertFalse(repository.state.first().settings.vibrations)
  }

  @Test
  fun setSoundsUpdatesTheSettings() = runTest {
    val viewModel = viewModel()

    viewModel.setSounds(false)

    assertFalse(repository.state.first().settings.sounds)
  }

  @Test
  fun resetDataClearsBansAndHistoryButKeepsSettings() = runTest {
    val viewModel = viewModel()
    repository.banDrawn("home-a")
    viewModel.setVibrations(false)

    viewModel.resetData()

    val state = repository.state.first()
    assertTrue(state.bans.isEmpty())
    assertTrue(state.history.isEmpty())
    assertFalse(state.settings.vibrations)
  }

  /** Holds every write until [gate] opens, to act while one is in flight. */
  private class GatedStore : DataStore<PlayerState> {
    val gate = CompletableDeferred<Unit>()
    override val data = MutableStateFlow(PlayerState())

    override suspend fun updateData(transform: suspend (t: PlayerState) -> PlayerState): PlayerState {
      gate.await()
      return transform(data.value).also { data.value = it }
    }
  }

  private fun viewModel(
    deck: List<Card> = this.deck,
    random: Random = Random(42)
  ): GameViewModel = GameViewModel(deck, repository, random)

  private fun repository(): PlayerStateRepository {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    // The file must not exist yet: DataStore reads an existing empty file as
    // corruption instead of treating it as the default value.
    val file = temporaryFolder.root.resolve("player_state.json")
    val dataStore = DataStoreFactory.create(
      scope = scope,
      produceFile = { file },
      serializer = PlayerStateSerializer
    )
    return PlayerStateRepository(dataStore)
  }

  private fun card(id: String, pile: Pile) = Card(
    id = id,
    pile = pile,
    foil = false,
    emoji = null,
    translations = mapOf("en" to CardText(title = "Title $id", description = "Description $id"))
  )
}
