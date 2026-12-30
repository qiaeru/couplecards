package com.qiaeru.couplecards.ui.feedback

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundSynthTest {

  private val sounds = mapOf(
    "draw" to SoundSynth.draw(),
    "charge" to SoundSynth.charge(),
    "reveal" to SoundSynth.reveal(false),
    "reveal-rare" to SoundSynth.reveal(true),
    "ban" to SoundSynth.ban(),
    "accepted" to SoundSynth.accepted(),
    "restored" to SoundSynth.restored()
  ) + (0 until SoundSynth.skipSteps).associate { "skipped-$it" to SoundSynth.skipped(it) }

  @Test
  fun everySoundIsAudibleAndNeverSaturates() {
    for ((name, pcm) in sounds) {
      val loudest = pcm.maxOf { abs(it.toInt()) }
      assertTrue("$name peaks at $loudest", loudest in 5_000..20_000)
    }
  }

  @Test
  fun everySoundStartsAndEndsWithoutAClick() {
    for ((name, pcm) in sounds) {
      assertTrue("$name starts at ${pcm.first()}", abs(pcm.first().toInt()) < 100)
      assertTrue("$name ends at ${pcm.last()}", abs(pcm.last().toInt()) < 10)
    }
  }

  @Test
  fun theSameSoundIsRenderedEachTime() {
    assertArrayEquals(SoundSynth.reveal(true), sounds.getValue("reveal-rare"))
    assertArrayEquals(SoundSynth.skipped(0), sounds.getValue("skipped-0"))
  }

  @Test
  fun theChargeSwellsUntilTheCardTurns() {
    val charge = sounds.getValue("charge")
    val half = (SoundSynth.CHARGE_SECONDS / 2 * SoundSynth.SAMPLE_RATE).toInt()

    assertTrue(energy(charge, half, 2 * half) > 1.5 * energy(charge, 0, half))
  }

  @Test
  fun aRareCardRingsLonger() {
    assertTrue(sounds.getValue("reveal-rare").size > 1.5 * sounds.getValue("reveal").size)
  }

  @Test
  fun aBanStepsDownAndAPlayedCardStepsUp() {
    fun stepsUp(pcm: ShortArray, first: Double, second: Double): Boolean {
      val start = SoundSynth.SAMPLE_RATE / 50
      val later = SoundSynth.SAMPLE_RATE / 5
      return strength(pcm, first, start) > strength(pcm, second, start) &&
        strength(pcm, second, later) > strength(pcm, first, later)
    }
    assertTrue(stepsUp(sounds.getValue("ban"), first = 440.0, second = 293.66))
    assertTrue(stepsUp(sounds.getValue("accepted"), first = 440.0, second = 587.33))
    assertTrue(stepsUp(sounds.getValue("restored"), first = 440.0, second = 587.33))
  }

  private fun energy(pcm: ShortArray, from: Int, to: Int): Double = (from until to).sumOf { pcm[it].toDouble() * pcm[it] }

  /** How strongly [freq] sounds over the 60 ms after sample [from]. */
  private fun strength(pcm: ShortArray, freq: Double, from: Int): Double {
    var re = 0.0
    var im = 0.0
    for (i in from until from + SoundSynth.SAMPLE_RATE * 60 / 1_000) {
      val angle = 2 * PI * freq * i / SoundSynth.SAMPLE_RATE
      re += pcm[i] * cos(angle)
      im += pcm[i] * sin(angle)
    }
    return hypot(re, im)
  }
}
