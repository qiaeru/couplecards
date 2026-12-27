package com.qiaeru.couplecards.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.tutorial.TARGET_NAV
import com.qiaeru.couplecards.ui.tutorial.tutorialTarget

internal class NavTab(val label: String, @DrawableRes val icon: Int, val selected: Boolean, val onClick: () -> Unit)

/** The pill that floats over the tabs; the current one stretches to show its name. */
@Composable
internal fun FloatingNav(tabs: List<NavTab>, modifier: Modifier = Modifier) {
  HorizontalFloatingToolbar(
    expanded = true,
    modifier = modifier.tutorialTarget(TARGET_NAV),
    expandedShadowElevation = 6.dp
  ) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      for (tab in tabs) NavPill(tab)
    }
  }
}

@Composable
private fun NavPill(tab: NavTab) {
  val scheme = MaterialTheme.colorScheme
  val motion = MaterialTheme.motionScheme
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val corner by animateDpAsState(if (pressed) 12.dp else 24.dp, motion.fastSpatialSpec(), label = "corner")
  val container by animateColorAsState(
    if (tab.selected) scheme.primary else scheme.primary.copy(alpha = 0f), motion.defaultEffectsSpec(), label = "container"
  )
  val content by animateColorAsState(
    if (tab.selected) scheme.onPrimary else LocalContentColor.current, motion.defaultEffectsSpec(), label = "content"
  )
  Row(
    modifier = Modifier
      .height(48.dp)
      .clip(RoundedCornerShape(corner))
      .background(container)
      .selectable(
        selected = tab.selected,
        interactionSource = interaction,
        indication = ripple(),
        role = Role.Tab,
        onClick = tab.onClick
      )
      .semantics { contentDescription = tab.label }
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AppIcon(tab.icon, tint = content)
    AnimatedVisibility(
      visible = tab.selected,
      enter = expandHorizontally(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
      exit = shrinkHorizontally(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
      Text(
        text = tab.label,
        // The pill already carries the name.
        modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
        color = content,
        // Past this, the longest name would push the bar off the screen.
        style = MaterialTheme.typography.labelLargeEmphasized.atMostScaled(1.4f),
        maxLines = 1,
        overflow = TextOverflow.Clip
      )
    }
  }
}

@Composable
private fun TextStyle.atMostScaled(max: Float): TextStyle {
  val scale = LocalDensity.current.fontScale
  return if (scale <= max) this else copy(fontSize = fontSize * (max / scale))
}

/** The same tabs on the left edge, for a phone on its side. */
@Composable
internal fun SideNav(tabs: List<NavTab>) {
  WideNavigationRail(modifier = Modifier.tutorialTarget(TARGET_NAV), arrangement = Arrangement.Center) {
    for (tab in tabs) {
      WideNavigationRailItem(
        selected = tab.selected,
        onClick = tab.onClick,
        icon = { AppIcon(tab.icon) },
        label = { Text(tab.label, maxLines = 1) },
        railExpanded = false
      )
    }
  }
}
