package com.qiaeru.couplecards.state

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val HISTORY_CAP = 500

@Serializable
enum class HistoryAction {
  @SerialName("returned")
  RETURNED,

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

@Serializable
data class PlayerState(
  val bans: Map<String, Long> = emptyMap(),
  val history: List<HistoryEntry> = emptyList(),
  val settings: Settings = Settings()
)
