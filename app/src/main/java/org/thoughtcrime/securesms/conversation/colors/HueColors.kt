/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.colors

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.util.DynamicTheme
import org.thoughtcrime.securesms.wallpaper.ChatWallpaper
import org.thoughtcrime.securesms.wallpaper.SingleColorChatWallpaper

/**
 * Hue's colour system: every chat has one colour, taken from its avatar colour, which fills the conversation.
 *
 * In light mode the colour is the background and your bubbles are black. In dark mode the background is a
 * deep shade of the colour and your bubbles take the bright version of it.
 */
object HueColors {

  /** Below this luminance, white reads better than black. */
  private const val DARK_COLOR_LUMINANCE = 0.2

  /** How much of the bright colour is left in the dark mode background. */
  private const val DARK_GROUND_AMOUNT = 0.21f

  private const val INK = 0xFF000000.toInt()

  /** The chat's own colour, as shown in the chat list. */
  @JvmStatic
  @ColorInt
  fun chatColor(recipient: Recipient): Int {
    val avatarColor = if (recipient.isSelf) AvatarColor.A210 else recipient.avatarColor
    return if (avatarColor.colorInt() == Color.TRANSPARENT) AvatarColor.A210.colorInt() else avatarColor.colorInt()
  }

  /** Black or white, whichever reads better on [color]. */
  @JvmStatic
  @ColorInt
  fun onColor(@ColorInt color: Int): Int {
    return if (ColorUtils.calculateLuminance(color) < DARK_COLOR_LUMINANCE) Color.WHITE else INK
  }

  /** The background of a conversation, used unless the user has picked a wallpaper. */
  @JvmStatic
  fun wallpaper(context: Context, recipient: Recipient): ChatWallpaper {
    val color = chatColor(recipient)
    val ground = if (DynamicTheme.isDarkTheme(context)) ColorUtils.blendARGB(INK, brighten(color), DARK_GROUND_AMOUNT) else color
    return SingleColorChatWallpaper(ground, 0f)
  }

  /** The colour of your own bubbles, used unless the user has picked a chat colour. */
  @JvmStatic
  fun outgoingBubble(context: Context, recipient: Recipient): ChatColors {
    val color = if (DynamicTheme.isDarkTheme(context)) brighten(chatColor(recipient)) else INK
    return ChatColors.forColor(ChatColors.Id.Auto, color)
  }

  /** Lifts the deep colours in the palette until black text reads on them. */
  @ColorInt
  private fun brighten(@ColorInt color: Int): Int {
    if (ColorUtils.calculateLuminance(color) >= DARK_COLOR_LUMINANCE) {
      return color
    }

    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    hsl[2] = 0.72f
    return ColorUtils.HSLToColor(hsl)
  }
}
