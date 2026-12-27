package android.graphics

/** Stands in for the Android class, which only throws in local tests. Holds what the palettes need. */
object Color {
  @JvmStatic
  fun rgb(red: Int, green: Int, blue: Int): Int = (0xff shl 24) or (red shl 16) or (green shl 8) or blue

  @JvmStatic
  fun red(color: Int): Int = (color shr 16) and 0xff

  @JvmStatic
  fun green(color: Int): Int = (color shr 8) and 0xff

  @JvmStatic
  fun blue(color: Int): Int = color and 0xff
}
