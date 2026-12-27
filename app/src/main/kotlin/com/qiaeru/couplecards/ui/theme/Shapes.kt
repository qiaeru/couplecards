@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import java.util.concurrent.ConcurrentHashMap

/** The shapes behind the emoji of the cards. */
private val CardShapes = listOf(
  MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Clover4Leaf,
  MaterialShapes.Flower, MaterialShapes.Cookie6Sided, MaterialShapes.Puffy,
  MaterialShapes.Clover8Leaf, MaterialShapes.Gem, MaterialShapes.SoftBurst,
  MaterialShapes.Cookie12Sided, MaterialShapes.Pentagon, MaterialShapes.Ghostish
)

/** Every card keeps the same shape everywhere it shows up. */
fun cardPolygon(cardId: String): RoundedPolygon = CardShapes[cardId.hashCode().mod(CardShapes.size)]

private val unitPaths = ConcurrentHashMap<RoundedPolygon, Path>()

/** This polygon as a path in the unit square, for [drawShape]. Shared: never change it. */
fun RoundedPolygon.unitPath(): Path = unitPaths.getOrPut(this) { Morph(this, this).toPath(0f) }

/** The shapes that change into one another. Matching two shapes is slow, so each pair is kept. */
object Morphs {
  val stage by lazy { Morph(MaterialShapes.Cookie12Sided, MaterialShapes.SoftBurst) }
  val cardBack by lazy { Morph(MaterialShapes.Cookie6Sided, MaterialShapes.SoftBurst) }
  val homePile by lazy { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf) }
  val swatch by lazy { Morph(MaterialShapes.Square, MaterialShapes.Cookie9Sided) }
  val outdoorPile by lazy { Morph(MaterialShapes.Sunny, MaterialShapes.Flower) }
}

/** Builds the shapes ahead, off the main thread. Home comes first: it shows first. */
fun warmUpShapes() {
  Morphs.homePile
  Morphs.outdoorPile
  Morphs.stage
  Morphs.cardBack
  Morphs.swatch
  CardShapes.forEach { it.unitPath() }
}

/** A [Morph] stopped at [progress], as a clip or background shape. */
class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
  private val matrix = Matrix()

  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
    val path = morph.toPath(progress)
    matrix.reset()
    matrix.translate(size.width / 2, size.height / 2)
    matrix.scale(size.width, size.height)
    matrix.translate(-0.5f, -0.5f)
    path.transform(matrix)
    return Outline.Generic(path)
  }
}

// Written and drawn on the main thread only.
private val sized = Path()
private val sizing = Matrix()

/** Draws a unit-square shape [path], [side] wide and turned by [degrees] around [center]. */
fun DrawScope.drawShape(path: Path, color: Color, center: Offset, side: Float, degrees: Float = 0f, alpha: Float = 1f) {
  // The path itself is scaled, not the canvas: Android 8 renders a path at its
  // own size, then stretches the result into a blur.
  sizing.reset()
  sizing.scale(side, side)
  sizing.translate(-0.5f, -0.5f)
  sized.rewind()
  sized.addPath(path)
  sized.transform(sizing)
  withTransform({
    translate(center.x, center.y)
    rotate(degrees, Offset.Zero)
  }) { drawPath(sized, color, alpha) }
}
