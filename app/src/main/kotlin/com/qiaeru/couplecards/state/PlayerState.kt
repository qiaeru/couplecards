package com.qiaeru.couplecards.state

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val HISTORY_CAP = 500

@Serializable
enum class HistoryAction {
  @SerialName("played")
  PLAYED,

  // Named before a card could be played.
  @SerialName("returned")
  SKIPPED,

  @SerialName("banned")
  BANNED
}

@Serializable
data class HistoryEntry(
  val id: String,
  val cardId: String,
  val action: HistoryAction,
  val drawnAt: Long
)

/** Auto, the default, follows the system theme. */
@Serializable
enum class ThemeMode {
  @SerialName("dark")
  DARK,

  @SerialName("light")
  LIGHT,

  @SerialName("system")
  SYSTEM
}

/** The color palette of the app; Dynamic follows the wallpaper (Android 12 and later). */
@Serializable
enum class PaletteChoice {
  @SerialName("couplecards")
  COUPLECARDS,

  @SerialName("sunset")
  SUNSET,

  @SerialName("lagoon")
  LAGOON,

  @SerialName("meadow")
  MEADOW,

  @SerialName("dynamic")
  DYNAMIC
}

@Serializable
data class Settings(
  val vibrations: Boolean = true,
  val sounds: Boolean = true,
  val theme: ThemeMode = ThemeMode.SYSTEM,
  val palette: PaletteChoice = PaletteChoice.COUPLECARDS,
  val tutorialSeen: Boolean = false
)

/** The phone this one syncs with, already paired in the Bluetooth settings of Android. */
@Serializable
data class Partner(val address: String, val name: String)

@Serializable
data class PlayerState(
  /** The banned cards, each with the time of the ban. */
  val bans: Map<String, Long> = emptyMap(),
  val history: List<HistoryEntry> = emptyList(),
  /** Cards whose entries left the capped [history], with their last draw: they stay discovered. */
  val drawnBefore: Map<String, Long> = emptyMap(),
  val settings: Settings = Settings(),
  // What follows lets two phones agree: see merge.
  /** The restored cards, each with the time it was restored. */
  val unbans: Map<String, Long> = emptyMap(),
  /** Ids of the history entries taken back by an undo. */
  val undone: Set<String> = emptySet(),
  /** Everything up to this time was erased on both phones. */
  val resetAt: Long = 0,
  val partner: Partner? = null
)
