/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import androidx.annotation.ColorInt
import androidx.core.view.children
import androidx.core.view.isVisible
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.util.views.DarkOverflowToolbar

/**
 * The top bar of a conversation, with a box behind each of its parts: the back button, the title and the actions.
 */
class HueBoxToolbar @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null
) : DarkOverflowToolbar(context, attrs) {

  private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.TRANSPARENT }
  private val radius = resources.getDimension(R.dimen.hue_bar_corner_radius)
  private val verticalInset = resources.getDimension(R.dimen.hue_conversation_toolbar_box_inset)

  fun setBoxColor(@ColorInt color: Int) {
    if (paint.color != color) {
      paint.color = color
      invalidate()
    }
  }

  override fun dispatchDraw(canvas: Canvas) {
    if (paint.color != Color.TRANSPARENT) {
      children
        .filter { it.isVisible && it.width > 0 }
        .forEach { canvas.drawRoundRect(it.left.toFloat(), verticalInset, it.right.toFloat(), height - verticalInset, radius, radius, paint) }
    }

    super.dispatchDraw(canvas)
  }
}
