/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.v2.items

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF

/**
 * A top corner cut out of a message's box, where its reactions go.
 *
 * @param width  With the gap between the reactions and the message.
 * @param height With that same gap.
 * @param radius The corners of the message and of the reactions.
 * @param gap    The inner corner is rounder by this much, so that the gap is even around the reactions.
 */
data class HueBoxNotch(
  val width: Float,
  val height: Float,
  val radius: Float,
  val gap: Float,
  val onLeft: Boolean
) {

  fun addBoxTo(path: Path, box: RectF) {
    val outline = Path()
    val edge = box.right - width
    val floor = box.top + height
    val inner = radius + gap
    val shoulder = minOf(radius, (box.bottom - floor) / 2f).coerceAtLeast(0f)

    outline.arcTo(box.left, box.top, box.left + 2 * radius, box.top + 2 * radius, 180f, 90f, true)
    outline.arcTo(edge - 2 * radius, box.top, edge, box.top + 2 * radius, 270f, 90f, false)
    outline.arcTo(edge, floor - 2 * inner, edge + 2 * inner, floor, 180f, -90f, false)
    outline.arcTo(box.right - 2 * shoulder, floor, box.right, floor + 2 * shoulder, 270f, 90f, false)
    outline.arcTo(box.right - 2 * shoulder, box.bottom - 2 * shoulder, box.right, box.bottom, 0f, 90f, false)
    outline.arcTo(box.left, box.bottom - 2 * radius, box.left + 2 * radius, box.bottom, 90f, 90f, false)
    outline.close()

    if (onLeft) {
      outline.transform(Matrix().apply { setScale(-1f, 1f, box.centerX(), box.centerY()) })
    }

    path.addPath(outline)
  }
}
