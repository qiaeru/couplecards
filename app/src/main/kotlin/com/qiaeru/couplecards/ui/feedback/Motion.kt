package com.qiaeru.couplecards.ui.feedback

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * True when the user turned animations off (Settings > Accessibility >
 * Remove animations, or the developer animator scale at 0). The reveal then
 * skips straight to the card.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** The system setting behind [LocalReducedMotion], followed as it changes. */
@Composable
internal fun systemReducedMotion(): Boolean {
  val resolver = LocalContext.current.contentResolver
  var reduced by remember(resolver) { mutableStateOf(resolver.animationsOff()) }
  DisposableEffect(resolver) {
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        reduced = resolver.animationsOff()
      }
    }
    resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
    onDispose { resolver.unregisterContentObserver(observer) }
  }
  return reduced
}

private fun ContentResolver.animationsOff() =
  Settings.Global.getFloat(this, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Phones with four cores or fewer get half the confetti. */
val isLowEndDevice: Boolean by lazy { Runtime.getRuntime().availableProcessors() <= 4 }

/** For the idle loops, which swing back and forth; the rest moves on springs. */
internal val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
