package com.qiaeru.couplecards.ui.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Plays the synthesized sound effects once, lazily, on a background thread.
 * Callers decide whether sounds are enabled via `Settings.sounds`; this
 * object does not read settings.
 */
object Sounds {

  private val executor = Executors.newSingleThreadExecutor()
  private val handler = Handler(Looper.getMainLooper())

  private val drawPcm by lazy { SoundSynth.draw() }
  private val chargePcm by lazy { SoundSynth.charge() }
  private val revealPcm by lazy { SoundSynth.reveal(false) }
  private val revealFoilPcm by lazy { SoundSynth.reveal(true) }
  private val banPcm by lazy { SoundSynth.ban() }
  private val acceptedPcm by lazy { SoundSynth.accepted() }
  private val restoredPcm by lazy { SoundSynth.restored() }
  private val skippedPcm by lazy { List(SoundSynth.skipSteps, SoundSynth::skipped) }

  // Used on the executor only.
  private var chargeTrack: AudioTrack? = null

  /** Renders every sound ahead, so none of them starts late the first time. */
  fun prepare() = schedule {
    val sounds = listOf(drawPcm, chargePcm, revealPcm, revealFoilPcm, banPcm, acceptedPcm, restoredPcm) + skippedPcm
    check(sounds.all { it.isNotEmpty() })
  }

  fun draw() = schedule { play(drawPcm) }

  fun charge() = schedule { chargeTrack = play(chargePcm) }

  /** Cuts [charge] short, for a draw left before the card turns over. */
  fun stopCharge() = schedule {
    chargeTrack?.setVolume(0f)
    chargeTrack = null
  }

  fun reveal(foil: Boolean) = schedule { play(if (foil) revealFoilPcm else revealPcm) }

  fun ban() = schedule { play(banPcm) }

  fun accepted() = schedule { play(acceptedPcm) }

  fun restored() = schedule { play(restoredPcm) }

  /** [streak] counts the skips in a row before this one. */
  fun skipped(streak: Int) = schedule { play(skippedPcm[streak.coerceAtMost(skippedPcm.lastIndex)]) }

  private fun schedule(action: () -> Unit) {
    // Rendering and track creation must not block the UI thread. A sound
    // effect is best effort: it must never crash the app, so any failure
    // (no audio device, emulator without audio) is ignored.
    executor.execute {
      try {
        action()
      } catch (_: Exception) {
      }
    }
  }

  private fun play(pcm: ShortArray): AudioTrack? {
    // One static track per play so several sounds can overlap.
    val track = AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build(),
      )
      .setAudioFormat(
        AudioFormat.Builder()
          .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
          .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
          .setSampleRate(SoundSynth.SAMPLE_RATE)
          .build(),
      )
      .setBufferSizeInBytes(pcm.size * 2)
      .setTransferMode(AudioTrack.MODE_STATIC)
      .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
      .build()
    try {
      track.write(pcm, 0, pcm.size)
      track.play()
    } catch (_: RuntimeException) {
      track.release()
      return null
    }
    val durationMs = pcm.size.toLong() * 1000L / SoundSynth.SAMPLE_RATE
    handler.postDelayed({ track.release() }, durationMs + 100)
    return track
  }
}
