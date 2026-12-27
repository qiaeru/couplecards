package com.qiaeru.couplecards.ui.card

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decoded emoji art from `assets/emoji/<slug>.webp`, shared by every screen. */
internal object EmojiCache {
  // 256 px ARGB images weigh 256 KB each: 48 of them stay under 13 MB and
  // cover one Collection screen plus the piles. The deck has some 150, so a
  // long scroll re-decodes, off the main thread.
  private val cache = LruCache<String, ImageBitmap>(48)

  fun peek(slug: String): ImageBitmap? = cache.get(slug)

  suspend fun load(context: Context, slug: String): ImageBitmap? {
    cache.get(slug)?.let { return it }
    val bitmap = withContext(Dispatchers.IO) {
      try {
        context.assets.open("emoji/$slug.webp").use { BitmapFactory.decodeStream(it) }
      } catch (_: IOException) {
        null
      }
    } ?: return null
    return bitmap.asImageBitmap().also { cache.put(slug, it) }
  }
}

/**
 * Draws the emoji art for [slug]. Decorative: the card text carries the
 * meaning, so it has no content description. An unknown slug draws nothing.
 */
@Composable
internal fun EmojiImage(slug: String, modifier: Modifier = Modifier) {
  val context = LocalContext.current.applicationContext
  val image by produceState(initialValue = EmojiCache.peek(slug), slug) {
    value = EmojiCache.load(context, slug)
  }
  val bitmap = image
  if (bitmap == null) {
    Box(modifier)
  } else {
    Image(bitmap = bitmap, contentDescription = null, modifier = modifier)
  }
}
