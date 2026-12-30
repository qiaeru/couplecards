package com.qiaeru.couplecards.ui.feedback

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
import android.os.VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
import android.os.VibrationEffect.Composition.PRIMITIVE_TICK
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import java.util.concurrent.ConcurrentHashMap

/** One beat of a [Haptic]: a primitive, its strength, and the pause before it in ms. */
internal class Beat(val primitive: Int, val scale: Float, val delay: Int = 0)

/**
 * The vibrations of the game. Phones with a precise motor play the [beats],
 * short and crisp; the others get the plain [pattern], on and off durations in
 * ms starting with an on duration.
 */
@SuppressLint("InlinedApi") // The primitives are plain numbers, played on Android 11 and later only.
enum class Haptic(internal val pattern: LongArray, internal vararg val beats: Beat) {
  PILE_TAP(longArrayOf(20), Beat(PRIMITIVE_CLICK, 0.7f)),
  REVEAL(
    longArrayOf(30, 40, 60),
    Beat(PRIMITIVE_QUICK_RISE, 0.5f), Beat(PRIMITIVE_CLICK, 1f), Beat(PRIMITIVE_TICK, 0.7f, 60), Beat(PRIMITIVE_TICK, 0.5f, 60)
  ),
  // A tap, then two beats as the celebration opens.
  ACCEPT(
    longArrayOf(25, 385, 25, 60, 45),
    Beat(PRIMITIVE_QUICK_FALL, 0.7f), Beat(PRIMITIVE_CLICK, 0.7f, 340), Beat(PRIMITIVE_CLICK, 1f, 70)
  ),
  RESTORE(longArrayOf(25), Beat(PRIMITIVE_QUICK_FALL, 0.7f)),
  // Two knocks, then the pop of the smoke.
  BAN(
    longArrayOf(20, 40, 20, 350, 15),
    Beat(PRIMITIVE_CLICK, 0.7f), Beat(PRIMITIVE_CLICK, 1f, 60), Beat(PRIMITIVE_TICK, 1f, 330)
  ),
  SKIP(longArrayOf(15), Beat(PRIMITIVE_TICK, 1f)),
  SWIPE_THRESHOLD(longArrayOf(8), Beat(PRIMITIVE_TICK, 0.7f))
}

object Haptics {

  private val effects = ConcurrentHashMap<Haptic, VibrationEffect>()

  /** Builds every effect ahead, off the main thread: asking the motor what it supports can cost a frame. */
  fun prepare(context: Context) {
    val vibrator = vibrator(context) ?: return
    Haptic.entries.forEach { effect(vibrator, it) }
  }

  fun play(context: Context, haptic: Haptic) {
    // getSystemService may return null: no vibration then, rather than a crash.
    val vibrator = vibrator(context) ?: return
    val effect = effect(vibrator, haptic)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      // Counted as part of a game: the switch in Settings decides, not the
      // system's own touch feedback.
      vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
    } else {
      vibrator.vibrate(effect)
    }
  }

  private fun effect(vibrator: Vibrator, haptic: Haptic) = effects.getOrPut(haptic) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator.supports(haptic)) composed(haptic) else plain(haptic)
  }

  // One unsupported primitive would silence the whole effect.
  @RequiresApi(Build.VERSION_CODES.R)
  private fun Vibrator.supports(haptic: Haptic) =
    areAllPrimitivesSupported(*IntArray(haptic.beats.size) { haptic.beats[it].primitive })

  @RequiresApi(Build.VERSION_CODES.R)
  private fun composed(haptic: Haptic): VibrationEffect =
    haptic.beats.fold(VibrationEffect.startComposition()) { effect, beat ->
      effect.addPrimitive(beat.primitive, beat.scale, beat.delay)
    }.compose()

  // Waveform format: leading 0 delay, then alternating on/off durations.
  private fun plain(haptic: Haptic): VibrationEffect =
    VibrationEffect.createWaveform(longArrayOf(0L) + haptic.pattern, -1)

  private fun vibrator(context: Context): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Vibrator::class.java)
    }
}
