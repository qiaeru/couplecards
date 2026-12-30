package com.qiaeru.couplecards.ui.feedback

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes the sound effects as 16-bit mono PCM: marimba notes, bubble
 * pops and a swish, in a small room. Every note belongs to D major
 * pentatonic, so two sounds that overlap stay in tune. Pure Kotlin (no
 * Android imports), so it can be tested on the JVM.
 */
object SoundSynth {

  // What nearly every phone plays natively: another rate adds latency.
  const val SAMPLE_RATE = 48_000

  /** How long [charge] rises before the card turns over, in seconds. */
  const val CHARGE_SECONDS = 1.15

  /** A bubble pops up: the card springs in. */
  fun draw(): ShortArray = render(0.45, level = 0.42) {
    pop(from = 220.0, to = D5, glide = 0.07, decay = 0.16, gain = 1.0)
    mallet(D4, start = 0.05, decay = 0.3, gain = 0.5)
  }

  /** Notes climb closer and closer together while the card shakes, and stop short of the root. */
  fun charge(): ShortArray = render(CHARGE_SECONDS + 0.25, level = 0.34) {
    val notes = listOf(A3, B3, D4, E4, FS4, A4, B4, D5, E5, FS5, A5, B5)
    notes.forEachIndexed { i, note ->
      val at = i / (notes.size - 1.0)
      mallet(note, start = CHARGE_SECONDS * at.pow(0.62) * 0.95, decay = 0.2, gain = 0.35 + 0.65 * at)
    }
  }

  /** The chord that lands with the confetti; a rare card gets a longer run and a shower of bells. */
  fun reveal(foil: Boolean): ShortArray = if (foil) {
    render(2.2, level = 0.55) {
      mallet(D3, decay = 1.2, gain = 0.8)
      listOf(D4, A4, D5, FS5, A5, D6, FS6).forEachIndexed { i, note ->
        mallet(note, start = i * 0.055, decay = 1.0, gain = 0.85)
      }
      val random = Random(7)
      val bells = listOf(D6, E6, FS6, A6, B6)
      repeat(12) { i ->
        bell(bells[random.nextInt(bells.size)], start = 0.42 + i * 0.075, decay = 0.7, gain = 0.26 * (1 - i / 14.0))
      }
    }
  } else {
    render(1.3, level = 0.5) {
      mallet(D3, decay = 0.8, gain = 0.7)
      listOf(D4, FS4, A4, E5, A5).forEachIndexed { i, note ->
        mallet(note, start = i * 0.04, decay = 0.75, gain = 0.8)
      }
      bell(D6, start = 0.22, decay = 0.7, gain = 0.2)
    }
  }

  /** Two muffled notes stepping down, the second one sagging, and a pop as the card goes up in smoke. */
  fun ban(): ShortArray = render(0.75, level = 0.45) {
    pop(from = 160.0, to = D5, glide = 0.04, decay = 0.12, gain = 0.7, start = BAN_POP_SECONDS)
    mallet(A4, decay = 0.16, gain = 0.8)
    mallet(D4, start = 0.11, decay = 0.28, gain = 1.0)
    pop(from = D4, to = 150.0, glide = 0.2, decay = 0.24, gain = 0.6, start = 0.11)
  }

  /** Two notes stepping up, then a bright chord and bells as the celebration opens. */
  fun accepted(): ShortArray = render(1.9, level = 0.5) {
    mallet(A4, decay = 0.25, gain = 0.7)
    mallet(D5, start = 0.09, decay = 0.35, gain = 0.8)
    mallet(D3, start = PARTY_SECONDS, decay = 0.9, gain = 0.6)
    listOf(D4, A4, D5, FS5, A5).forEachIndexed { i, note ->
      mallet(note, start = PARTY_SECONDS + i * 0.045, decay = 0.8, gain = 0.75)
    }
    listOf(D6, FS6, A6, FS6, A6, B6).forEachIndexed { i, note ->
      bell(note, start = PARTY_SECONDS + 0.3 + i * 0.09, decay = 0.6, gain = 0.2)
    }
  }

  /** Two notes stepping up and a small pop: a banned card is back. */
  fun restored(): ShortArray = render(0.6, level = 0.42) {
    mallet(A4, decay = 0.25, gain = 0.8)
    mallet(D5, start = 0.09, decay = 0.35, gain = 0.9)
    pop(from = 400.0, to = A5, glide = 0.05, decay = 0.09, gain = 0.35, start = 0.09)
  }

  /** The swish of a card swept off the table, with a note that climbs from one skip to the next. */
  fun skipped(step: Int): ShortArray = render(0.45, level = 0.3) {
    swish(from = 900.0, to = 3_600.0, seconds = 0.2, gain = 1.0)
    pop(from = SKIP_NOTES[step] / 2, to = SKIP_NOTES[step], glide = 0.05, decay = 0.16, gain = 0.5, start = 0.05)
  }

  /** How many different [skipped] there are. */
  val skipSteps get() = SKIP_NOTES.size

  /** From the tap on Play to the celebration, and from the tap on Ban to the smoke. */
  private const val PARTY_SECONDS = 0.43
  private const val BAN_POP_SECONDS = 0.45

  private const val D3 = 146.83
  private const val A3 = 220.0
  private const val B3 = 246.94
  private const val D4 = 293.66
  private const val E4 = 329.63
  private const val FS4 = 369.99
  private const val A4 = 440.0
  private const val B4 = 493.88
  private const val D5 = 587.33
  private const val E5 = 659.26
  private const val FS5 = 739.99
  private const val A5 = 880.0
  private const val B5 = 987.77
  private const val D6 = 1_174.66
  private const val E6 = 1_318.51
  private const val FS6 = 1_479.98
  private const val A6 = 1_760.0
  private const val B6 = 1_975.53

  private val SKIP_NOTES = listOf(D4, E4, FS4, A4, B4, D5, E5, FS5)

  /** Mixes [seconds] of sound, adds the room and brings the loudest sample to [level]. */
  private fun render(seconds: Double, level: Double, play: Mix.() -> Unit): ShortArray {
    val dry = Mix((seconds * SAMPLE_RATE).roundToInt()).apply(play).samples
    val wet = room(dry)
    val loudest = wet.maxOf { abs(it) }
    val fade = SAMPLE_RATE / 20
    return ShortArray(wet.size) { i ->
      // Ends at zero whatever still rings, or the cut would click.
      val end = ((wet.size - 1 - i).toDouble() / fade).coerceAtMost(1.0)
      (wet[i] / loudest * level * end * Short.MAX_VALUE).roundToInt().toShort()
    }
  }

  private class Mix(size: Int) {
    val samples = DoubleArray(size)

    /** A wooden bar: the higher partials of the strike die first. */
    fun mallet(note: Double, start: Double = 0.0, decay: Double, gain: Double) {
      partial(note, start, decay, gain)
      partial(note * 3.93, start, decay * 0.28, gain * 0.24)
      partial(note * 9.2, start, decay * 0.07, gain * 0.1)
    }

    /** A small bell, for the sparkle: its partials ring on. */
    fun bell(note: Double, start: Double = 0.0, decay: Double, gain: Double) {
      partial(note, start, decay, gain)
      partial(note * 2.76, start, decay * 0.5, gain * 0.35)
    }

    /** A drop of water: the pitch slides from one note to another. */
    fun pop(from: Double, to: Double, glide: Double, decay: Double, gain: Double, start: Double = 0.0) =
      tone(start, decay, gain) { t -> from * (to / from).pow((t / glide).coerceAtMost(1.0)) }

    private fun partial(freq: Double, start: Double, decay: Double, gain: Double) {
      // Above this, a phone speaker only hisses.
      if (freq < 12_000) tone(start, decay, gain) { freq }
    }

    /** [decay] is the time to fall by 60 dB. */
    private inline fun tone(start: Double, decay: Double, gain: Double, freqAt: (Double) -> Double) {
      val first = (start * SAMPLE_RATE).roundToInt()
      var phase = 0.0
      for (i in first until minOf(samples.size, first + (decay * SAMPLE_RATE).roundToInt())) {
        val t = (i - first).toDouble() / SAMPLE_RATE
        samples[i] += gain * (t / ATTACK).coerceAtMost(1.0) * exp(-6.9 * t / decay) * sin(phase)
        // Accumulating the phase keeps glides free of clicks.
        phase += 2 * PI * freqAt(t) / SAMPLE_RATE
      }
    }

    /** Noise through a band-pass filter that slides from one pitch to another. */
    fun swish(from: Double, to: Double, seconds: Double, gain: Double) {
      val random = Random(3)
      var low = 0.0
      var band = 0.0
      for (i in 0 until (seconds * SAMPLE_RATE).roundToInt()) {
        val at = i / (seconds * SAMPLE_RATE)
        val f = 2 * sin(PI * from * (to / from).pow(at) / SAMPLE_RATE)
        low += f * band
        band += f * (random.nextDouble(-1.0, 1.0) - low - 0.5 * band)
        samples[i] += gain * band * sin(PI * at).pow(2)
      }
    }
  }

  private const val ATTACK = 0.002

  /** A small room: four echoes that repeat, blurred together, under the dry sound. */
  private fun room(dry: DoubleArray): DoubleArray {
    val wet = DoubleArray(dry.size)
    for (delay in intArrayOf(1_423, 1_559, 1_693, 1_787)) {
      val line = DoubleArray(delay)
      var damped = 0.0
      for (i in dry.indices) {
        val out = line[i % delay]
        // The walls soak up the high notes.
        damped += 0.45 * (out - damped)
        line[i % delay] = dry[i] + 0.68 * damped
        wet[i] += out / 4
      }
    }
    for (delay in intArrayOf(241, 83)) {
      val line = DoubleArray(delay)
      for (i in wet.indices) {
        val held = line[i % delay]
        val fed = wet[i] + 0.5 * held
        line[i % delay] = fed
        wet[i] = held - 0.5 * fed
      }
    }
    return DoubleArray(dry.size) { dry[it] + 0.22 * wet[it] }
  }
}
