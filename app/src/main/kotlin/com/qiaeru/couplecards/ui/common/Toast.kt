package com.qiaeru.couplecards.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qiaeru.couplecards.R

/**
 * A message pill. One with an action also carries a close button, since it
 * stays until the user reacts. Any of them can be swiped away sideways.
 */
@Composable
internal fun Toast(data: SnackbarData) = key(data) {
  val visuals = data.visuals
  val scheme = MaterialTheme.colorScheme
  val swipe = rememberSwipeToDismissBoxState()
  SwipeToDismissBox(
    state = swipe,
    backgroundContent = {},
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 560.dp),
    onDismiss = { if (it != SwipeToDismissBoxValue.Settled) data.dismiss() }
  ) {
    Surface(shape = CircleShape, color = scheme.inverseSurface, contentColor = scheme.inverseOnSurface, shadowElevation = 6.dp) {
      Row(
        modifier = Modifier
          .heightIn(min = 56.dp)
          .padding(start = 24.dp, end = if (visuals.withDismissAction) 6.dp else 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(visuals.message, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMediumEmphasized)
        visuals.actionLabel?.let { action ->
          TextButton(
            onClick = data::performAction,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.textButtonColors(contentColor = scheme.inversePrimary)
          ) { Text(action) }
        }
        if (visuals.withDismissAction) {
          IconButton(onClick = data::dismiss) { AppIcon(R.drawable.ic_close, stringResource(R.string.common_dismiss), 20.dp) }
        }
      }
    }
  }
}
