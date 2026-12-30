@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** What a list shows when it has nothing: a big shape, a title, a hint and an optional way out. */
@Composable
internal fun EmptyState(
  title: String,
  hint: String,
  modifier: Modifier = Modifier,
  emoji: String = "love-letter",
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 40.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Rolls into place, and again when another filter comes up empty.
    val pop = remember(title) { Animatable(0f) }
    LaunchedEffect(pop) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    EmojiBadge(
      emoji,
      MaterialShapes.Cookie9Sided.toShape(),
      MaterialTheme.colorScheme.secondaryContainer,
      144.dp,
      Modifier.graphicsLayer {
        scaleX = 0.6f + 0.4f * pop.value
        scaleY = scaleX
        rotationZ = -30f * (1f - pop.value)
      }
    )
    Text(
      text = title,
      modifier = Modifier.padding(top = 12.dp),
      style = MaterialTheme.typography.headlineSmallEmphasized,
      textAlign = TextAlign.Center
    )
    Text(
      text = hint,
      modifier = Modifier.widthIn(max = 300.dp),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center
    )
    if (actionLabel != null && onAction != null) {
      BigButton(actionLabel, null, onAction, Modifier.padding(top = 8.dp), height = ButtonDefaults.MinHeight)
    }
  }
}
