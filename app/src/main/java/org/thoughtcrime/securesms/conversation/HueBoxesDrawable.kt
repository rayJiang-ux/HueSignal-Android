/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import java.util.function.Supplier

/**
 * The background of a message that is split into several boxes, such as a photo and its caption. It is white, and takes
 * its colour from a colour filter like the other message backgrounds.
 *
 * [boxes] is read on every draw, because the boxes follow the message's layout. Without any, it is one box.
 */
class HueBoxesDrawable(
  private val radius: Float,
  private val boxes: Supplier<List<RectF>>
) : Drawable() {

  private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

  override fun draw(canvas: Canvas) {
    val current = boxes.get().ifEmpty { listOf(RectF(bounds)) }
    current.forEach { canvas.drawRoundRect(it, radius, radius, paint) }
  }

  override fun setAlpha(alpha: Int) {
    paint.alpha = alpha
    invalidateSelf()
  }

  override fun setColorFilter(colorFilter: ColorFilter?) {
    paint.colorFilter = colorFilter
    invalidateSelf()
  }

  @Deprecated("Deprecated in Java")
  override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
