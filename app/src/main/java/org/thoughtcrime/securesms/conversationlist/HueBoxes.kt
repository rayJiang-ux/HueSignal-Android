/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversationlist

import androidx.recyclerview.widget.GridLayoutManager
import org.signal.emoji.EmojiStrings
import org.thoughtcrime.securesms.conversationlist.model.Conversation
import org.thoughtcrime.securesms.database.MessageTypes
import org.thoughtcrime.securesms.database.model.ThreadWithRecipient

/**
 * Where a chat's box sits in the grid at the top of the chat list, and how much room it has.
 *
 * @param start The first of the grid's [HueBoxes.COLUMNS] columns that the box covers.
 * @param span How many columns it covers.
 */
data class HueBox(val start: Int, val span: Int, val size: Size) {

  val isFirstInRow: Boolean get() = start == 0
  val isLastInRow: Boolean get() = start + span == HueBoxes.COLUMNS

  /**
   * A box grows with its message, from [minHeightDp] until the text reaches [maxLines]. Boxes side by side are as tall as the taller one.
   *
   * @param pictureHeightDp The height while the box shows a photo or video, at the default font size.
   */
  enum class Size(val minHeightDp: Int, val pictureHeightDp: Int, val textSizeSp: Float, val maxLines: Int, val paddingDp: Int) {
    LARGE(minHeightDp = 104, pictureHeightDp = 176, textSizeSp = 22f, maxLines = 5, paddingDp = 15),
    MEDIUM(minHeightDp = 94, pictureHeightDp = 156, textSizeSp = 17f, maxLines = 6, paddingDp = 14),
    NARROW(minHeightDp = 94, pictureHeightDp = 136, textSizeSp = 15f, maxLines = 7, paddingDp = 12),
    WIDE(minHeightDp = 78, pictureHeightDp = 176, textSizeSp = 18f, maxLines = 5, paddingDp = 15)
  }
}

/**
 * Shows the pinned chats as boxes at the top of the chat list, and the unread ones as boxes below them, newest first.
 * The two groups are laid out separately, so a pinned chat's box keeps its place when messages come in.
 */
object HueBoxes {

  const val COLUMNS = 6

  /** Three rows. Further unread chats stay ordinary rows, so the boxes can't push the list off the screen for good. */
  private const val MAX_UNREAD_BOXES = 6

  private val ROWS = listOf(
    listOf(HueBox(0, 4, HueBox.Size.LARGE), HueBox(4, 2, HueBox.Size.NARROW)),
    listOf(HueBox(0, 3, HueBox.Size.MEDIUM), HueBox(3, 3, HueBox.Size.MEDIUM)),
    listOf(HueBox(0, 2, HueBox.Size.NARROW), HueBox(2, 4, HueBox.Size.MEDIUM))
  )

  private val FULL_ROW = HueBox(0, COLUMNS, HueBox.Size.WIDE)

  /**
   * Gives the pinned chats in the first page their boxes, then moves the newest unread chats up below them and gives them
   * theirs. Muted chats only get a box when pinned. Nothing is added or removed, so the list's paging is unaffected.
   */
  @JvmStatic
  fun arrange(firstPage: List<Conversation>): List<Conversation> {
    val threads = firstPage.filter { it.type == Conversation.Type.THREAD && !it.threadRecord.isArchived }
    val pinned = threads.filter { it.threadRecord.isPinned }
    val unread = threads
      .filter { !it.threadRecord.isPinned && !it.threadRecord.isRead && !it.threadRecord.recipient.isMuted }
      .sortedByDescending { it.threadRecord.date }
      .take(MAX_UNREAD_BOXES)

    if (pinned.isEmpty() && unread.isEmpty()) {
      return firstPage
    }

    // The boxes need no "Pinned" heading, and "Chats" would repeat the screen's title. Both are marked, so that the list can hide them.
    val rows = (firstPage - (pinned + unread).toSet()).map {
      if (it.type == Conversation.Type.PINNED_HEADER || it.type == Conversation.Type.UNPINNED_HEADER) Conversation(it.threadRecord, FULL_ROW) else it
    }
    val (pinnedHeading, otherRows) = rows.partition { it.type == Conversation.Type.PINNED_HEADER }

    return pinnedHeading + inBoxes(pinned) + inBoxes(unread) + otherRows
  }

  private fun inBoxes(conversations: List<Conversation>): List<Conversation> {
    return conversations.zip(layout(conversations.size)) { conversation, box -> Conversation(conversation.threadRecord, box) }
  }

  /** The boxes for [count] chats. One left alone in the last row fills it. */
  fun layout(count: Int): List<HueBox> {
    return List(count) { index ->
      if (index % 2 == 0 && index == count - 1) FULL_ROW else ROWS[(index / 2) % ROWS.size][index % 2]
    }
  }

  /** Whether the chat's newest message is a photo, video or GIF that its row in the list would show in miniature. */
  @JvmStatic
  fun hasPicture(thread: ThreadWithRecipient): Boolean {
    val extra = thread.extra

    return thread.snippetUri != null &&
      thread.isMessageRequestAccepted &&
      !thread.recipient.isBlocked &&
      !thread.isScheduledMessage &&
      !MessageTypes.isDraftMessageType(thread.type) &&
      extra?.isViewOnce != true &&
      extra?.deletedBy == null &&
      listOf(EmojiStrings.PHOTO, EmojiStrings.VIDEO, EmojiStrings.GIF).any { thread.body.startsWith(it) }
  }

  /**
   * Gives the boxes their columns. Everything else fills the row.
   *
   * @param conversations The chat list as it is shown now, or null while the list shows something else.
   */
  class SpanLookup(private val conversations: () -> List<Conversation?>?) : GridLayoutManager.SpanSizeLookup() {

    override fun getSpanSize(position: Int): Int = boxAt(position)?.span ?: COLUMNS

    override fun getSpanIndex(position: Int, spanCount: Int): Int = boxAt(position)?.start ?: 0

    private fun boxAt(position: Int): HueBox? = conversations()?.getOrNull(position)?.hueBox
  }
}
