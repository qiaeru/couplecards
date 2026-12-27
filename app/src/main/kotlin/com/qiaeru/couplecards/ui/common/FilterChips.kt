package com.qiaeru.couplecards.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** A row of filters that scrolls sideways; the chosen one changes shape and color. */
@Composable
internal fun <T> FilterChips(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 16.dp)
      .selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    for ((value, label) in options) {
      FilledTonalToggleButton(
        checked = value == selected,
        onCheckedChange = { onSelect(value) },
        modifier = Modifier.semantics { role = Role.RadioButton }
      ) {
        Text(label, maxLines = 1)
      }
    }
  }
}
