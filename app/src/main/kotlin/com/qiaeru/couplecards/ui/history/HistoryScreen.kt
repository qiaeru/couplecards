@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.emojiOrDefault
import com.qiaeru.couplecards.deck.textFor
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.HistoryEntry
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.EmojiBadge
import com.qiaeru.couplecards.ui.common.EmptyState
import com.qiaeru.couplecards.ui.common.FilterChips
import com.qiaeru.couplecards.ui.common.RareTag
import com.qiaeru.couplecards.ui.common.TabScreen
import com.qiaeru.couplecards.ui.common.TabTitle
import com.qiaeru.couplecards.ui.common.appLocale
import com.qiaeru.couplecards.ui.common.formatDrawnAt
import com.qiaeru.couplecards.ui.common.titleHyphens
import com.qiaeru.couplecards.ui.pileLabel
import com.qiaeru.couplecards.ui.theme.cardPolygon
import com.qiaeru.couplecards.ui.theme.pileColors
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@Composable
fun HistoryScreen(
  viewModel: GameViewModel,
  onOpenPreview: (String) -> Unit
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  if (!uiState.loaded) {
    // Nothing but the background until the deck is ready.
    return
  }
  val filter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val history = uiState.playerState.history
  val entries = remember(history, filter, uiState.cardsById, uiState.bannedIds) {
    filterHistory(history, filter, uiState.cardsById, uiState.bannedIds)
  }
  val standing = remember(history, uiState.bannedIds) { standingBans(history, uiState.bannedIds).mapTo(HashSet()) { it.id } }
  val locale = appLocale()
  val zone = ZoneId.systemDefault()
  val language = locale.language
  // Checked again on each return to the app, which may have stayed open overnight.
  var today by remember { mutableStateOf(LocalDate.now(zone)) }
  LifecycleResumeEffect(zone) {
    today = LocalDate.now(zone)
    onPauseOrDispose {}
  }

  // The stats always cover the full history, whatever the filter shows.
  val total = history.size
  val bannedCount = standing.size
  val stats = if (history.isEmpty()) {
    null
  } else {
    pluralStringResource(R.plurals.history_stats_draws, total, total) +
      " · " + pluralStringResource(R.plurals.history_stats_banned, bannedCount, bannedCount)
  }

  TabScreen { padding ->
    if (history.isEmpty()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(padding)
      ) {
        TabTitle(stringResource(R.string.history_title))
        EmptyState(
          title = stringResource(R.string.history_empty_title),
          hint = stringResource(R.string.history_empty_hint)
        )
      }
    } else {
      val groups = remember(entries, zone, today) { groupHistory(entries, ZonedDateTime.now(zone)) }
      LazyColumn(
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
      ) {
        item(key = "title") {
          TabTitle(stringResource(R.string.history_title), Modifier.padding(horizontal = 16.dp), stats)
        }
        item(key = "filters") {
          FilterChips(
            options = listOf(
              HistoryFilter.ALL to stringResource(R.string.collection_filter_all),
              HistoryFilter.HOME to pileLabel(Pile.HOME),
              HistoryFilter.OUTDOOR to pileLabel(Pile.OUTDOOR),
              HistoryFilter.PLAYED to stringResource(R.string.history_filter_played),
              HistoryFilter.SKIPPED to stringResource(R.string.history_filter_skipped),
              HistoryFilter.BANNED to stringResource(R.string.history_filter_banned)
            ),
            selected = filter,
            onSelect = viewModel::setHistoryFilter,
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp)
          )
        }
        if (entries.isEmpty()) {
          item {
            val banned = filter == HistoryFilter.BANNED
            EmptyState(
              title = stringResource(
                if (banned) R.string.collection_empty_banned_title else R.string.history_empty_filter_title
              ),
              hint = stringResource(
                if (banned) R.string.collection_empty_banned_hint else R.string.history_empty_filter_hint
              ),
              actionLabel = stringResource(R.string.common_showAll),
              onAction = { viewModel.setHistoryFilter(HistoryFilter.ALL) }
            )
          }
        }
        groups.forEach { (group, groupEntries) ->
          item(key = "header-${group.name}", contentType = "header") {
            Text(
              text = stringResource(
                when (group) {
                  HistoryGroup.TODAY -> R.string.history_groups_today
                  HistoryGroup.YESTERDAY -> R.string.history_groups_yesterday
                  HistoryGroup.WEEK -> R.string.history_groups_week
                  HistoryGroup.MONTH -> R.string.history_groups_month
                  HistoryGroup.OLDER -> R.string.history_groups_older
                }
              ),
              style = MaterialTheme.typography.titleSmallEmphasized,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp)
                .semantics { heading() }
            )
          }
          itemsIndexed(
            items = groupEntries,
            key = { _, entry -> entry.id },
            contentType = { _, _ -> "row" }
          ) { index, entry ->
            HistoryRow(
              entry = entry,
              card = uiState.cardsById[entry.cardId],
              restored = entry.action == HistoryAction.BANNED && entry.id !in standing,
              locale = locale,
              zone = zone,
              language = language,
              index = index,
              count = groupEntries.size,
              modifier = Modifier.animateItem(),
              onClick = { onOpenPreview(entry.cardId) }
            )
          }
        }
      }
    }
  }
}

/** One entry of the history, [restored] if its ban was lifted since. Only a card that still exists can be opened. */
@Composable
private fun HistoryRow(
  entry: HistoryEntry,
  card: Card?,
  restored: Boolean,
  locale: Locale,
  zone: ZoneId,
  language: String,
  index: Int,
  count: Int,
  modifier: Modifier,
  onClick: () -> Unit
) {
  // Formatting walks the calendar classes: keep it out of the row recomposition.
  val (date, time) = remember(entry.drawnAt, locale, zone) { formatDrawnAt(entry.drawnAt, locale, zone) }
  val drawnAt = stringResource(
    R.string.history_entry_drawnAt,
    stringResource(R.string.common_dateAtTime, date, time)
  )
  val title = card?.textFor(language)?.title ?: stringResource(R.string.history_card_deleted)
  val titleStyle = MaterialTheme.typography.titleMediumEmphasized.copy(hyphens = titleHyphens())
  val scheme = MaterialTheme.colorScheme
  val rowModifier = modifier.padding(horizontal = 16.dp)
  val shapes = ListItemDefaults.segmentedShapes(index, count)
  val colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainer)
  val leadingContent: @Composable (() -> Unit)? = card?.let { c ->
    {
      // toShape is @Composable, so it stays out of the remember block.
      EmojiBadge(
        slug = c.emojiOrDefault(),
        shape = remember(c.id) { cardPolygon(c.id) }.toShape(),
        color = pileColors(c.pile).container,
        size = 52.dp
      )
    }
  }
  val trailingContent: @Composable () -> Unit = {
    val banned = entry.action == HistoryAction.BANNED && !restored
    val (icon, label) = if (restored) R.drawable.ic_return to R.string.history_action_restored else when (entry.action) {
      HistoryAction.PLAYED -> R.drawable.ic_check to R.string.history_action_played
      HistoryAction.SKIPPED -> R.drawable.ic_redraw to R.string.history_action_skipped
      HistoryAction.BANNED -> R.drawable.ic_ban to R.string.history_action_banned
    }
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(if (banned) scheme.errorContainer else scheme.secondaryContainer),
      contentAlignment = Alignment.Center
    ) {
      AppIcon(icon, stringResource(label), 20.dp, if (banned) scheme.onErrorContainer else scheme.onSecondaryContainer)
    }
  }
  val supportingContent: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(drawnAt, style = MaterialTheme.typography.bodySmall)
      if (card != null && card.foil) {
        RareTag(stringResource(R.string.draw_foil_rare))
      }
    }
  }
  if (card == null) {
    SegmentedListItem(
      shapes = shapes,
      modifier = rowModifier,
      enabled = true,
      leadingContent = leadingContent,
      trailingContent = trailingContent,
      supportingContent = supportingContent,
      colors = colors
    ) {
      Text(title, style = titleStyle)
    }
  } else {
    SegmentedListItem(
      onClick = onClick,
      shapes = shapes,
      modifier = rowModifier,
      enabled = true,
      leadingContent = leadingContent,
      trailingContent = trailingContent,
      supportingContent = supportingContent,
      colors = colors
    ) {
      Text(title, style = titleStyle)
    }
  }
}
