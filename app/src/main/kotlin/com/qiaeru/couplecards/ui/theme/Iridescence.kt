package com.qiaeru.couplecards.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import org.intellij.lang.annotations.Language

// Three theme colors folded over each other like light on an oil film. Every
// time factor is a whole number, so the loop over 2 pi has no seam.
@Language("AGSL")
private const val FILM = """
uniform float2 size;
uniform float time;
uniform float2 tilt;
layout(color) uniform half4 first;
layout(color) uniform half4 second;
layout(color) uniform half4 third;

half4 main(float2 position) {
  float2 p = position / size.x * 2.4 + tilt * 1.6;
  p += 0.55 * float2(sin(p.y * 1.7 + time), cos(p.x * 1.5 - time));
  p += 0.35 * float2(sin(p.y * 2.9 - time), cos(p.x * 2.3 + time));
  float a = 0.5 + 0.5 * sin(p.x * 2.0 + p.y);
  float b = 0.5 + 0.5 * sin(p.y * 2.2 - p.x + 1.7);
  half4 film = mix(mix(first, second, half(smoothstep(0.1, 0.9, a))), third, half(smoothstep(0.35, 0.95, b)));
  float ridge = pow(0.5 + 0.5 * sin((p.x + p.y) * 4.0), 12.0);
  return half4(mix(film.rgb, half3(1.0), half(0.38 * ridge)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class Film(private val colors: List<Color>) {
  private val shader = RuntimeShader(FILM)

  init {
    listOf("first", "second", "third").forEachIndexed { i, name -> shader.setColorUniform(name, colors[i].toArgb()) }
  }

  fun brush(width: Float, height: Float, time: Float, tilt: Offset): Brush {
    shader.setFloatUniform("size", width, height)
    shader.setFloatUniform("time", time)
    shader.setFloatUniform("tilt", tilt.x, tilt.y)
    // A new brush each time: Compose would reuse the shader of an equal one.
    return ShaderBrush(shader)
  }
}

// Compiling the shader is slow and the Collection shows up to a dozen films at
// once: they share one, which each drawing sets up for itself.
private var lastFilm: Pair<List<Color>, Any>? = null

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun filmOf(colors: List<Color>): Film {
  lastFilm?.let { (key, film) -> if (key == colors) return film as Film }
  return Film(colors).also { lastFilm = colors to it }
}

/**
 * The living surface of a rare card: a film of the theme's colors that flows
 * by itself when [animated] and shifts with [tilt] (-1 to 1 on each axis).
 * Shaders need Android 13; older phones get a plain gradient.
 */
@Composable
fun Modifier.iridescent(animated: Boolean = true, tilt: () -> Offset = { Offset.Zero }): Modifier {
  val scheme = MaterialTheme.colorScheme
  val colors = listOf(scheme.primary, scheme.tertiary, scheme.secondaryContainer)
  val time = if (animated && !LocalReducedMotion.current) {
    rememberInfiniteTransition(label = "film").animateFloat(
      initialValue = 0f,
      targetValue = (2 * Math.PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
      label = "time"
    )
  } else {
    null
  }
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    val film = remember(colors) { filmOf(colors) }
    return drawWithCache {
      onDrawBehind { drawRect(film.brush(size.width, size.height, time?.value ?: 1f, tilt())) }
    }
  }
  return drawWithCache {
    val brush = Brush.linearGradient(colors)
    onDrawBehind { drawRect(brush) }
  }
}
