/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversationlist

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import org.signal.core.ui.util.ViewUtil
import org.thoughtcrime.securesms.conversationlist.model.Conversation

/**
 * Draws a small mark between the boxes and the chats below them.
 *
 * @param conversations The chat list as it is shown now, or null while the list shows something else.
 */
class HueBoxDivider(private val mark: Drawable, private val conversations: () -> List<Conversation?>?) : RecyclerView.ItemDecoration() {

  private val space = ViewUtil.dpToPx(20)

  override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
    outRect.set(0, if (isBelowBoxes(parent.getChildAdapterPosition(view))) space else 0, 0, 0)
  }

  override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
    for (i in 0 until parent.childCount) {
      val child = parent.getChildAt(i)

      if (isBelowBoxes(parent.getChildAdapterPosition(child))) {
        val left = (parent.width - mark.intrinsicWidth) / 2
        val top = child.top + child.translationY.toInt() - (space + mark.intrinsicHeight) / 2

        mark.setBounds(left, top, left + mark.intrinsicWidth, top + mark.intrinsicHeight)
        mark.draw(canvas)
      }
    }
  }

  /** Whether this is the first chat that isn't in a box. The hidden "Chats" heading can sit between it and the last box. */
  private fun isBelowBoxes(position: Int): Boolean {
    val list = conversations() ?: return false
    val conversation = list.getOrNull(position) ?: return false

    if (conversation.type != Conversation.Type.THREAD || conversation.hueBox != null) {
      return false
    }

    val above = list.getOrNull(position - 1)
    val aboveHeading = if (above?.type == Conversation.Type.UNPINNED_HEADER) list.getOrNull(position - 2) else above

    return aboveHeading?.type == Conversation.Type.THREAD && aboveHeading.hueBox != null
  }
}
