@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.draw

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.unitPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** The Material shapes a card throws around when it lands. */
internal class Confetti(private val density: Float) {
  private class Piece(
    val shape: Int,
    val color: Int,
    val angle: Float,
    val speed: Float,
    val size: Float,
    val spin: Float
  )

  private val paths = listOf(
    MaterialShapes.Heart, MaterialShapes.Cookie6Sided, MaterialShapes.Sunny,
    MaterialShapes.Pill, MaterialShapes.Clover4Leaf, MaterialShapes.Circle
  ).map { it.unitPath() }

  private var pieces = emptyList<Piece>()
  private var life = LIFE_NANOS
  private var throws = 0

  /** True for a [puff] of smoke, false for confetti. */
  var smoke = false
    private set

  // Read while drawing only, so a frame redraws the canvas and nothing else.
  private var ageNanos by mutableLongStateOf(-1L)

  /** Throws a new handful and runs until the last piece has faded. */
  suspend fun burst(rare: Boolean) {
    smoke = false
    val count = ((if (rare) 56 else 30) * density).toInt()
    pieces = List(count) { i ->
      Piece(
        // A rare card throws hearts only.
        shape = if (rare) 0 else i % paths.size,
        color = i,
        angle = (2 * PI * (i + Random.nextFloat()) / count).toFloat(),
        speed = Random.nextFloat() * 420f + 320f,
        size = Random.nextFloat() * 16f + 12f,
        spin = Random.nextFloat() * 720f - 360f
      )
    }
    run(LIFE_NANOS)
  }

  /** Where a banned card was: a few round clouds that swell and thin out. */
  suspend fun puff() {
    smoke = true
    pieces = List(12) { i ->
      Piece(
        shape = paths.lastIndex,
        color = i,
        angle = (2 * PI * (i + Random.nextFloat()) / 12).toFloat(),
        speed = Random.nextFloat() * 120f + 110f,
        size = Random.nextFloat() * 34f + 26f,
        spin = 0f
      )
    }
    run(SMOKE_NANOS)
  }

  private suspend fun run(nanos: Long) {
    life = nanos
    val current = ++throws
    val start = withFrameNanos { it }
    do {
      val now = withFrameNanos { it }
      // A ban right after the reveal: its smoke takes over from the confetti.
      if (current != throws) return
      ageNanos = now - start
    } while (ageNanos < nanos)
    clear()
  }

  fun clear() {
    pieces = emptyList()
    ageNanos = -1L
  }

  /** Draws the pieces flying out of the center, then falling. */
  fun DrawScope.draw(colors: List<Color>) {
    if (ageNanos < 0) return
    val t = ageNanos / 1e9f
    val fade = ((life / 1e9f - t) / if (smoke) 0.4f else 0.5f).coerceIn(0f, 1f)
    // Air drag: fast at first, then almost still while gravity takes over.
    val reach = (1f - exp(-3.2f * t)) / 1.6f
    // Smoke rises a little, confetti falls.
    val fall = if (smoke) -40f * t else 260f * t * t
    for (piece in pieces) {
      val distance = piece.speed * reach
      drawShape(
        path = paths[piece.shape],
        color = colors[piece.color % colors.size],
        center = Offset(
          size.width / 2 + (cos(piece.angle) * distance).dp.toPx(),
          size.height / 2 + (sin(piece.angle) * distance + fall).dp.toPx()
        ),
        side = piece.size.dp.toPx() * (t / 0.12f).coerceAtMost(1f),
        degrees = piece.spin * t,
        alpha = fade
      )
    }
  }

  private companion object {
    const val LIFE_NANOS = 1_800_000_000L
    const val SMOKE_NANOS = 550_000_000L
  }
}
