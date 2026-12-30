package com.qiaeru.couplecards.ui.preview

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.textFor
import com.qiaeru.couplecards.draw.discoveredIds
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.common.BigButton
import com.qiaeru.couplecards.ui.common.HeightClass
import com.qiaeru.couplecards.ui.common.cardKey
import com.qiaeru.couplecards.ui.common.cardLanguage
import com.qiaeru.couplecards.ui.common.heightClass
import com.qiaeru.couplecards.ui.common.isShortLandscape
import com.qiaeru.couplecards.ui.common.sharedContainer
import com.qiaeru.couplecards.ui.draw.CardStage
import com.qiaeru.couplecards.ui.feedback.Haptic
import com.qiaeru.couplecards.ui.feedback.Haptics
import com.qiaeru.couplecards.ui.feedback.Sounds
import com.qiaeru.couplecards.ui.pileLabel
import com.qiaeru.couplecards.ui.theme.pileColors
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

@Composable
fun PreviewScreen(
  cardId: String,
  viewModel: GameViewModel,
  onExit: () -> Unit,
  onToast: (message: String, undoBan: Boolean) -> Unit
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val vibrationsEnabled = uiState.playerState.settings.vibrations
  val soundsEnabled = uiState.playerState.settings.sounds

  // A card unknown to the deck or never drawn can never be
  // previewed: leave right away.
  LaunchedEffect(cardId) {
    viewModel.uiState.filter { it.loaded }.first().let { state ->
      val known = cardId in state.cardsById
      val discovered = cardId in discoveredIds(state.playerState)
      if (!known || !discovered) {
        onExit()
      }
    }
  }

  val card = uiState.cardsById[cardId] ?: return
  val banned = cardId in uiState.bannedIds
  val pile = pileColors(card.pile)
  val scheme = MaterialTheme.colorScheme
  val text = card.textFor(cardLanguage())
  val bannedMessage = stringResource(R.string.collection_toast_banned)
  val restoredMessage = stringResource(R.string.collection_toast_restored)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(pile.container)
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val landscape = isShortLandscape()
    val compact = heightClass() != HeightClass.REGULAR
    val height = if (compact) ButtonDefaults.MinHeight else ButtonDefaults.MediumContainerHeight
    val stage: @Composable (Modifier) -> Unit = { stageModifier ->
      CardStage(
        card = card,
        label = pileLabel(card.pile),
        text = text,
        animateReveal = false,
        swipeEnabled = false,
        modifier = stageModifier,
        cardModifier = Modifier.sharedContainer(cardKey(cardId))
      )
    }
    val actions: @Composable (Modifier) -> Unit = { actionsModifier ->
      Column(
        modifier = actionsModifier.widthIn(max = 480.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (banned) {
          BigButton(
            text = stringResource(R.string.collection_action_unban),
            icon = R.drawable.ic_return,
            onClick = {
              if (vibrationsEnabled) Haptics.play(context, Haptic.RESTORE)
              if (soundsEnabled) Sounds.restored()
              viewModel.unbanCard(cardId)
              onToast(restoredMessage, false)
            },
            modifier = Modifier.fillMaxWidth(),
            height = height,
            colors = ButtonDefaults.buttonColors(containerColor = pile.accent, contentColor = pile.onAccent)
          )
        } else {
          BigButton(
            text = stringResource(R.string.collection_action_ban),
            icon = R.drawable.ic_ban,
            onClick = {
              if (vibrationsEnabled) Haptics.play(context, Haptic.BAN)
              if (soundsEnabled) Sounds.ban()
              viewModel.banCard(cardId)
              onToast(bannedMessage, true)
            },
            modifier = Modifier.fillMaxWidth(),
            height = height,
            colors = ButtonDefaults.buttonColors(containerColor = scheme.surfaceContainerLowest, contentColor = scheme.error)
          )
        }
        BigButton(
          text = stringResource(R.string.draw_action_close),
          icon = R.drawable.ic_close,
          onClick = onExit,
          modifier = Modifier.fillMaxWidth(),
          height = height,
          colors = ButtonDefaults.buttonColors(containerColor = lerp(pile.container, pile.accent, 0.16f), contentColor = pile.onContainer)
        )
      }
    }
    if (landscape) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp)
      ) {
        stage(Modifier.weight(1f))
        actions(Modifier.width(260.dp))
      }
    } else {
      stage(Modifier.padding(bottom = (if (compact) 72.dp else 104.dp) * LocalDensity.current.fontScale.coerceIn(1f, 2f)))
      actions(
        Modifier
          .align(Alignment.BottomCenter)
          .padding(start = 16.dp, end = 16.dp, bottom = if (compact) 12.dp else 20.dp)
      )
    }
  }
}
