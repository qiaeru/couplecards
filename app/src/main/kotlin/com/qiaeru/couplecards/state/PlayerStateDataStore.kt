package com.qiaeru.couplecards.state

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore

val Context.playerStateDataStore: DataStore<PlayerState> by dataStore(
  fileName = "player_state.json",
  serializer = PlayerStateSerializer,
  // A corrupted file would otherwise make every launch fail: start over
  // with an empty state rather than lock the player out of the app.
  corruptionHandler = ReplaceFileCorruptionHandler { PlayerState() }
)
