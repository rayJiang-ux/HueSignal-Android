/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversationlist

import org.thoughtcrime.securesms.conversationlist.model.Conversation

/**
 * Picks the unread chats that are shown as big colour blocks at the top of the chat list.
 */
object HueBlocks {

  private const val MAX_BLOCKS = 2

  /**
   * Moves the newest unread chats in the first page to the top and marks them as blocks. Muted chats stay
   * where they are. Nothing is added or removed, so the list's paging is unaffected.
   */
  @JvmStatic
  fun promote(firstPage: List<Conversation>): List<Conversation> {
    val blocks = firstPage
      .filter { it.type == Conversation.Type.THREAD && !it.threadRecord.isRead && !it.threadRecord.isArchived && !it.threadRecord.recipient.isMuted }
      .sortedByDescending { it.threadRecord.date }
      .take(MAX_BLOCKS)

    if (blocks.isEmpty()) {
      return firstPage
    }

    return blocks.mapIndexed { index, conversation -> Conversation(conversation.threadRecord, index + 1) } + (firstPage - blocks.toSet())
  }
}
