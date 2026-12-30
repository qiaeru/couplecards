@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.collection

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.textFor
import com.qiaeru.couplecards.draw.discoveredIds
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.card.MiniCardFront
import com.qiaeru.couplecards.ui.card.TileCorner
import com.qiaeru.couplecards.ui.card.TileShape
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.EmptyState
import com.qiaeru.couplecards.ui.common.FilterChips
import com.qiaeru.couplecards.ui.common.PrivateKeyboard
import com.qiaeru.couplecards.ui.common.TabScreen
import com.qiaeru.couplecards.ui.common.TabTitle
import com.qiaeru.couplecards.ui.common.cardKey
import com.qiaeru.couplecards.ui.common.cardLanguage
import com.qiaeru.couplecards.ui.common.roundedClip
import com.qiaeru.couplecards.ui.common.sharedContainer
import com.qiaeru.couplecards.ui.pileLabel
import com.qiaeru.couplecards.ui.theme.cardPolygon
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.iridescent
import com.qiaeru.couplecards.ui.theme.unitPath

@Composable
fun CollectionScreen(
  viewModel: GameViewModel,
  onOpenPreview: (String) -> Unit
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  if (!uiState.loaded) {
    // Nothing but the background until the deck is ready.
    return
  }
  val filter by viewModel.collectionFilter.collectAsStateWithLifecycle()
  // Screen state only: gone when the screen leaves composition.
  var query by rememberSaveable { mutableStateOf("") }
  val language = cardLanguage()
  // Filtering the deck is the slow part here: it only reruns when an input changes.
  val discovered = remember(uiState.playerState) { discoveredIds(uiState.playerState) }
  val banned = uiState.bannedIds
  // Key on the bans map, not on banned: banned is a fresh keys view each read.
  val scoped = remember(uiState.cards, filter, uiState.playerState.bans, discovered) {
    scopeCards(uiState.cards, filter, discovered, banned)
  }
  // "0 / 0" would say nothing, and the undiscovered cards always "0": count the whole deck instead.
  val counted = if (scoped.isEmpty() || filter == CollectionFilter.UNDISCOVERED) uiState.cards else scoped
  val progress = remember(counted, discovered) { collectionProgress(counted, discovered) }
  val results = remember(scoped, query, discovered, language) { searchCards(scoped, query, discovered, language) }

  // The card drawn last hops in once the user arrives, so it is easy to find.
  val freshId = remember { uiState.playerState.history.firstOrNull()?.cardId }
  var hopped by rememberSaveable { mutableStateOf(false) }

  val counter = "${progress.seen} / ${progress.total} ${stringResource(R.string.collection_counter_label)}"
  // Wider tiles with a larger font, or the titles would not fit.
  val tileWidth = 104.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
  TabScreen(fillWidth = true) { padding ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = tileWidth),
      modifier = Modifier.fillMaxSize().imePadding(),
      contentPadding = padding,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      item(key = "title", contentType = "title", span = { GridItemSpan(maxLineSpan) }) {
        TabTitle(stringResource(R.string.collection_title), subtitle = counter)
      }
      item(key = "tools", contentType = "tools", span = { GridItemSpan(maxLineSpan) }) {
        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Discovered(if (progress.total == 0) 0f else progress.seen.toFloat() / progress.total)
          SearchField(query = query, onQueryChange = { query = it })
          if (query.isNotBlank()) {
            Text(
              text = pluralStringResource(R.plurals.collection_search_results, results.size, results.size),
              modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          FilterChips(
            options = listOf(
              CollectionFilter.ALL to stringResource(R.string.collection_filter_all),
              CollectionFilter.HOME to pileLabel(Pile.HOME),
              CollectionFilter.OUTDOOR to pileLabel(Pile.OUTDOOR),
              CollectionFilter.RARE to stringResource(R.string.collection_filter_rare),
              CollectionFilter.BANNED to stringResource(R.string.collection_filter_banned),
              CollectionFilter.UNDISCOVERED to stringResource(R.string.collection_filter_undiscovered)
            ),
            selected = filter,
            onSelect = viewModel::setCollectionFilter,
            modifier = Modifier.bleed(16.dp)
          )
        }
      }
      if (results.isEmpty()) {
        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
          if (query.isNotBlank()) {
            EmptyState(
              title = stringResource(R.string.collection_search_empty_title),
              hint = stringResource(R.string.collection_search_empty_hint),
              emoji = "crystal-ball",
              actionLabel = stringResource(R.string.collection_search_clear),
              onAction = { query = "" }
            )
          } else {
            // The other filters always have cards, undiscovered ones included.
            val seenAll = filter == CollectionFilter.UNDISCOVERED
            EmptyState(
              title = stringResource(
                if (seenAll) R.string.collection_empty_undiscovered_title else R.string.collection_empty_banned_title
              ),
              hint = stringResource(
                if (seenAll) R.string.collection_empty_undiscovered_hint else R.string.collection_empty_banned_hint
              ),
              emoji = "crystal-ball",
              actionLabel = stringResource(R.string.common_showAll),
              onAction = { viewModel.setCollectionFilter(CollectionFilter.ALL) }
            )
          }
        }
      }
      items(results, key = { it.id }, contentType = { if (it.id in discovered) "card" else "locked" }) { card ->
        CollectionTile(
          card = card,
          discovered = card.id in discovered,
          banned = card.id in banned,
          language = language,
          modifier = Modifier.animateItem().then(if (card.id == freshId) Modifier.hopIn(hopped) { hopped = true } else Modifier),
          onClick = { onOpenPreview(card.id) }
        )
      }
    }
  }
}

private val TileClip = roundedClip(TileCorner)

/** Lets a row scroll to the screen edges through the grid's side padding. */
private fun Modifier.bleed(side: Dp) = layout { measurable, constraints ->
  val extra = side.roundToPx()
  val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra))
  layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/** How much of the filtered deck has been drawn at least once. */
@Composable
private fun Discovered(fraction: Float) {
  // Coming back from a preview, the bar stays where it was.
  var reached by rememberSaveable { mutableFloatStateOf(0f) }
  val shown = remember { Animatable(reached) }
  val motion = MaterialTheme.motionScheme
  LaunchedEffect(fraction) {
    reached = fraction
    shown.animateTo(fraction, motion.slowSpatialSpec())
  }
  LinearWavyProgressIndicator(
    progress = { shown.value.coerceIn(0f, 1f) },
    // The subtitle already says the count.
    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
  )
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  PrivateKeyboard {
    TextField(
      value = query,
      onValueChange = onQueryChange,
      modifier = Modifier.fillMaxWidth().then(if (focused) Modifier.border(2.dp, scheme.primary, CircleShape) else Modifier),
      interactionSource = interaction,
      placeholder = { Text(stringResource(R.string.collection_search), maxLines = 1) },
      leadingIcon = { AppIcon(R.drawable.ic_search) },
      trailingIcon = if (query.isEmpty()) null else {
        {
          IconButton(onClick = { onQueryChange("") }) {
            AppIcon(R.drawable.ic_close, stringResource(R.string.collection_search_clear), 20.dp)
          }
        }
      },
      singleLine = true,
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      shape = CircleShape,
      colors = TextFieldDefaults.colors(
        focusedContainerColor = scheme.surfaceContainerHighest,
        unfocusedContainerColor = scheme.surfaceContainerHigh,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
      )
    )
  }
}

@Composable
private fun CollectionTile(
  card: Card,
  discovered: Boolean,
  banned: Boolean,
  language: String,
  modifier: Modifier,
  onClick: () -> Unit
) {
  val tile = modifier.fillMaxWidth().aspectRatio(0.78f)
  if (!discovered) {
    LockedTile(card, tile)
    return
  }
  val scheme = MaterialTheme.colorScheme
  val motion = MaterialTheme.motionScheme
  val title = card.textFor(language).title
  val tileDescription = stringResource(
    when {
      banned && card.foil -> R.string.collection_tile_bannedRare_label
      banned -> R.string.collection_tile_banned_label
      card.foil -> R.string.collection_tile_drawnRare_label
      else -> R.string.collection_tile_drawn_label
    },
    title
  )
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val press by animateFloatAsState(if (pressed) 0.92f else 1f, motion.fastSpatialSpec(), label = "press")
  Box(
    modifier = tile
      .graphicsLayer {
        scaleX = press
        scaleY = press
      }
      .sharedContainer(cardKey(card.id), TileClip)
      .clip(TileShape)
      .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
      .clearAndSetSemantics {
        contentDescription = tileDescription
        role = Role.Button
        onClick { onClick(); true }
      }
  ) {
    MiniCardFront(card, title, Modifier.fillMaxSize(), faded = banned)
    if (banned) {
      Box(
        Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp).clip(CircleShape).background(scheme.error),
        contentAlignment = Alignment.Center
      ) { AppIcon(R.drawable.ic_ban, size = 18.dp, tint = scheme.onError) }
    }
  }
}

/** Hops into place unless it has [hopped] already: coming back from a preview must not replay it. */
@Composable
private fun Modifier.hopIn(hopped: Boolean, onHop: () -> Unit): Modifier {
  val hop = remember { Animatable(if (hopped) 1f else 0.6f) }
  LaunchedEffect(Unit) {
    onHop()
    hop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 260f))
  }
  return graphicsLayer {
    scaleX = hop.value
    scaleY = hop.value
  }
}

/** A card still to discover shows its shape only; a rare one, its colors too. */
@Composable
private fun LockedTile(card: Card, modifier: Modifier) {
  val scheme = MaterialTheme.colorScheme
  val label = stringResource(R.string.collection_tile_locked_label)
  val shape = cardPolygon(card.id).unitPath()
  Box(
    modifier = modifier
      .clip(TileShape)
      .background(scheme.surfaceContainer)
      .semantics { contentDescription = label },
    contentAlignment = Alignment.Center
  ) {
    Box(
      Modifier
        .fillMaxWidth(0.68f)
        .aspectRatio(1f)
        .then(
          if (card.foil) {
            Modifier.clip(cardPolygon(card.id).toShape()).iridescent(animated = false)
          } else {
            // Drawn, not clipped: clipping to a shape this complex is slow.
            Modifier.drawBehind { drawShape(shape, scheme.surfaceContainerHighest, Offset(size.width / 2, size.height / 2), size.width) }
          }
        ),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = stringResource(R.string.collection_tile_locked_placeholder),
        modifier = Modifier.clearAndSetSemantics {},
        style = MaterialTheme.typography.headlineMediumEmphasized,
        color = if (card.foil) scheme.onSurface else scheme.outline
      )
    }
  }
}
