package com.qiaeru.couplecards.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.qiaeru.couplecards.deck.Pile
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data class Draw(val pile: Pile) : NavKey

@Serializable
data object Collection : NavKey

@Serializable
data object History : NavKey

@Serializable
data class Preview(val cardId: String) : NavKey

@Serializable
data object Settings : NavKey
