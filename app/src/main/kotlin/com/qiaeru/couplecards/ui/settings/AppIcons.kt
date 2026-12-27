package com.qiaeru.couplecards.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.ColorRes
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.state.PaletteChoice

/**
 * The launcher icons, one activity alias each in the manifest. Android keeps
 * which alias is enabled, so the choice needs no storage of its own.
 */
internal enum class AppIconChoice(
  private val alias: String,
  val palette: PaletteChoice,
  @ColorRes val background: Int,
  @ColorRes val foreground: Int
) {
  // Bears the name of the activity of earlier versions, so the shortcuts
  // already on home screens keep working.
  COUPLECARDS("MainActivity", PaletteChoice.COUPLECARDS, R.color.icon_couplecards_background, R.color.icon_couplecards_foreground),
  SUNSET("IconSunset", PaletteChoice.SUNSET, R.color.icon_sunset_background, R.color.icon_sunset_foreground),
  LAGOON("IconLagoon", PaletteChoice.LAGOON, R.color.icon_lagoon_background, R.color.icon_lagoon_foreground),
  MEADOW("IconMeadow", PaletteChoice.MEADOW, R.color.icon_meadow_background, R.color.icon_meadow_foreground),
  DYNAMIC("IconDynamic", PaletteChoice.DYNAMIC, R.color.icon_dynamic_background, R.color.icon_dynamic_foreground);

  private fun component(context: Context) = ComponentName(context.packageName, "com.qiaeru.couplecards.$alias")

  /** Picks this icon; [applyPending] puts it in place. */
  fun select() {
    pending = this
  }

  // Turns this icon on, then the others off, so one is always there to launch.
  private fun apply(context: Context) {
    val manager = context.packageManager
    for (icon in listOf(this) + (entries - this)) {
      val state = if (icon == this) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
      } else {
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
      }
      manager.setComponentEnabledSetting(icon.component(context), state, PackageManager.DONT_KILL_APP)
    }
  }

  companion object {
    private var pending: AppIconChoice? = null

    /**
     * Swaps the launcher icon once the app is out of sight: Android closes an
     * app whose launcher entry gets disabled.
     */
    fun applyPending(context: Context) {
      val icon = pending ?: return
      pending = null
      if (icon != current(context)) icon.apply(context)
    }

    fun current(context: Context): AppIconChoice = pending ?: entries.firstOrNull {
      context.packageManager.getComponentEnabledSetting(it.component(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } ?: COUPLECARDS
  }
}
