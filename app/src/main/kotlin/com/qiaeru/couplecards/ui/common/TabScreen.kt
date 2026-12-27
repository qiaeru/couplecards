package com.qiaeru.couplecards.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The frame of a tab. [content] runs under the floating navigation: it must
 * end with the padding it is given, and start with a [TabTitle]. On a tablet
 * it stays in a readable column, unless it can [fillWidth].
 */
@Composable
internal fun TabScreen(fillWidth: Boolean = false, content: @Composable (PaddingValues) -> Unit) {
  val screen = LocalScreenPadding.current
  val direction = LocalLayoutDirection.current
  Box(
    Modifier
      .fillMaxSize()
      .padding(
        start = screen.calculateStartPadding(direction),
        top = screen.calculateTopPadding(),
        end = screen.calculateEndPadding(direction)
      ),
    contentAlignment = Alignment.TopCenter
  ) {
    Box(if (fillWidth) Modifier else Modifier.widthIn(max = 720.dp)) {
      content(PaddingValues(start = 16.dp, end = 16.dp, bottom = screen.calculateBottomPadding() + 16.dp))
    }
  }
}

/** The title of a tab, lined up with the logo of Home. It scrolls away with the content. */
@Composable
internal fun TabTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
  val landscape = isShortLandscape()
  val type = MaterialTheme.typography
  Column(modifier.fillMaxWidth().padding(start = 8.dp, top = if (landscape) 8.dp else 20.dp, end = 8.dp, bottom = 12.dp)) {
    Text(title, Modifier.semantics { heading() }, style = if (landscape) type.titleLargeEmphasized else type.headlineLargeEmphasized)
    if (subtitle != null) {
      // Read again when a filter changes the count.
      Text(subtitle, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = type.titleSmallEmphasized)
    }
  }
}
