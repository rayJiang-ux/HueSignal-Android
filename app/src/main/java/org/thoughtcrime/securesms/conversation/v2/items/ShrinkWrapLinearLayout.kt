/*
 * Copyright 2024 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.v2.items

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.LinearLayoutCompat
import org.signal.core.util.dp

/**
 * Custom LinearLayoutCompat that will intercept EXACTLY measure-specs and
 * overwrite them with AT_MOST. This guarantees that wrap_content is respected
 * when the Layout is within a constraintlayout.
 */
class ShrinkWrapLinearLayout @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null
) : LinearLayoutCompat(context, attrs) {

  /** Hue: how wide a message's box is. */
  enum class BoxWidth {
    /** As wide as what is in it. */
    CONTENT,

    /** Widened to the next of a few widths, so that boxes below each other line up. */
    STEPS,

    /** All the room there is. */
    FULL
  }

  var boxWidth: BoxWidth = BoxWidth.CONTENT
    set(value) {
      if (field != value) {
        field = value
        requestLayout()
      }
    }

  /** The larger one is also the width of a photo, media_bubble_max_width. */
  private val steps = intArrayOf(120.dp, 240.dp)

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val shrinkWrapWidthSpec = shrinkWrapWidthMeasureSpec(widthMeasureSpec)
    super.onMeasure(shrinkWrapWidthSpec, heightMeasureSpec)

    val available = if (MeasureSpec.getMode(shrinkWrapWidthSpec) == MeasureSpec.UNSPECIFIED) measuredWidth else MeasureSpec.getSize(shrinkWrapWidthSpec)
    val target = when (boxWidth) {
      BoxWidth.CONTENT -> measuredWidth
      BoxWidth.STEPS -> steps.firstOrNull { it >= measuredWidth } ?: available
      BoxWidth.FULL -> available
    }
    if (target > measuredWidth) {
      setMeasuredDimension(minOf(target, available), measuredHeight)
    }
  }

  private fun shrinkWrapWidthMeasureSpec(widthMeasureSpec: Int): Int {
    val mode = MeasureSpec.getMode(widthMeasureSpec)
    val size = MeasureSpec.getSize(widthMeasureSpec)

    return if (mode == MeasureSpec.EXACTLY) {
      MeasureSpec.makeMeasureSpec(size, MeasureSpec.AT_MOST)
    } else {
      widthMeasureSpec
    }
  }
}
