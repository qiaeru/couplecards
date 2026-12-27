package com.qiaeru.couplecards.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Pile

@Composable
fun pileLabel(pile: Pile): String = stringResource(
  when (pile) {
    Pile.HOME -> R.string.piles_home_label
    Pile.OUTDOOR -> R.string.piles_outdoor_label
  }
)