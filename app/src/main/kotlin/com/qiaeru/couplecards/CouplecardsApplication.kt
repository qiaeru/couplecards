package com.qiaeru.couplecards

import android.app.Application
import android.content.Context
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.DeckLoader
import com.qiaeru.couplecards.state.PlayerStateRepository
import com.qiaeru.couplecards.state.playerStateDataStore
import com.qiaeru.couplecards.sync.PartnerSync
import com.qiaeru.couplecards.ui.feedback.Haptics
import com.qiaeru.couplecards.ui.feedback.Sounds
import com.qiaeru.couplecards.ui.theme.warmUpSchemes
import com.qiaeru.couplecards.ui.theme.warmUpShapes
import kotlin.concurrent.thread

class AppContainer(context: Context) {

  // The deck never changes during a session, so it is parsed exactly once.
  val deck: List<Card> by lazy { DeckLoader(context).load() }

  val playerStateRepository: PlayerStateRepository by lazy {
    PlayerStateRepository(context.playerStateDataStore)
  }

  val partnerSync: PartnerSync by lazy { PartnerSync(context, playerStateRepository) }
}

class CouplecardsApplication : Application() {

  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    // All would hold the main thread: the deck at launch, the rest in the
    // first frame of the screens that need it.
    thread(name = "warm-up") {
      container.deck
      warmUpShapes()
      warmUpSchemes()
      Haptics.prepare(this)
      Sounds.prepare()
    }
  }
}
