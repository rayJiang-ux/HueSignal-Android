/*
 * Copyright 2023 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.v2.items

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.ConversationMessage
import org.thoughtcrime.securesms.conversation.colors.HueColors
import org.thoughtcrime.securesms.conversation.v2.items.V2ConversationItemUtils.isThumbnailAtBottomOfBubble
import org.thoughtcrime.securesms.util.hasNoBubble
import org.signal.core.ui.R as CoreUiR

/**
 * Color information for conversation items.
 */
class V2ConversationItemTheme(
  private val context: Context,
  private val conversationContext: V2ConversationContext
) {

  @ColorInt
  fun getReplyIconBackgroundColor(conversationMessage: ConversationMessage): Int {
    return if (conversationContext.hasWallpaper()) {
      if (conversationMessage.threadRecipient.isReleaseNotes) {
        ContextCompat.getColor(context, CoreUiR.color.signal_colorSurface1)
      } else {
        HueColors.boxColor(context, conversationMessage.threadRecipient) // Hue: a shade of the chat's colour
      }
    } else {
      Color.TRANSPARENT
    }
  }

  @ColorInt
  fun getReplyIconColor(conversationMessage: ConversationMessage): Int {
    return if (conversationContext.hasWallpaper() && !conversationMessage.threadRecipient.isReleaseNotes) {
      HueColors.onColor(HueColors.boxColor(context, conversationMessage.threadRecipient))
    } else {
      ContextCompat.getColor(context, R.color.signal_icon_tint_secondary)
    }
  }

  /** Hue: null for the standard colour. */
  @ColorInt
  fun getReactionBoxColor(conversationMessage: ConversationMessage): Int? {
    return if (conversationContext.hasWallpaper() && !conversationMessage.threadRecipient.isReleaseNotes) {
      HueColors.reactionColor(context, conversationMessage.threadRecipient)
    } else {
      null
    }
  }

  @ColorInt
  fun getFooterForegroundColor(
    conversationMessage: ConversationMessage
  ): Int {
    if (conversationMessage.messageRecord.isThumbnailAtBottomOfBubble(context)) {
      return ContextCompat.getColor(context, CoreUiR.color.signal_colorOnCustom)
    }

    if (conversationMessage.messageRecord.isOutgoing && conversationMessage.messageRecord.hasNoBubble(context) && !conversationContext.hasWallpaper()) {
      return conversationContext.getColorizer().getIncomingFooterTextColor(context, conversationContext.hasWallpaper())
    }

    if (!conversationMessage.messageRecord.isOutgoing && conversationMessage.threadRecipient.isReleaseNotes) {
      return ContextCompat.getColor(context, R.color.release_notes_bubble_text)
    }

    return getColor(
      conversationMessage,
      conversationContext.getColorizer()::getOutgoingFooterTextColor,
      conversationContext.getColorizer()::getIncomingFooterTextColor
    )
  }

  @ColorInt
  fun getBodyTextColor(
    conversationMessage: ConversationMessage
  ): Int {
    if (!conversationMessage.messageRecord.isOutgoing && conversationMessage.threadRecipient.isReleaseNotes) {
      return ContextCompat.getColor(context, R.color.release_notes_bubble_text)
    }
    return getColor(
      conversationMessage,
      conversationContext.getColorizer()::getOutgoingBodyTextColor,
      conversationContext.getColorizer()::getIncomingBodyTextColor
    )
  }

  @ColorInt
  fun getBodyBubbleColor(
    conversationMessage: ConversationMessage
  ): Int {
    if (conversationMessage.messageRecord.hasNoBubble(context)) {
      return Color.TRANSPARENT
    }

    return getFooterBubbleColor(conversationMessage)
  }

  @ColorInt
  fun getFooterBubbleColor(
    conversationMessage: ConversationMessage
  ): Int {
    return if (conversationMessage.messageRecord.isOutgoing) {
      Color.TRANSPARENT
    } else if (conversationMessage.threadRecipient.isReleaseNotes) {
      ContextCompat.getColor(context, R.color.release_notes_bubble)
    } else {
      if (conversationContext.hasWallpaper()) {
        HueColors.boxColor(context, conversationMessage.threadRecipient) // Hue: a shade of the chat's colour
      } else {
        ContextCompat.getColor(context, R.color.conversation_item_recv_bubble_color_normal)
      }
    }
  }

  @ColorInt
  private fun getColor(
    conversationMessage: ConversationMessage,
    outgoingColor: (Context) -> Int,
    incomingColor: (Context, Boolean) -> Int
  ): Int {
    return if (conversationMessage.messageRecord.isOutgoing) {
      outgoingColor(context)
    } else {
      incomingColor(context, conversationContext.hasWallpaper())
    }
  }
}
