/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation.colors

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import org.signal.core.models.recipients.RecipientId
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.util.DynamicTheme
import org.thoughtcrime.securesms.wallpaper.ChatWallpaper
import org.thoughtcrime.securesms.wallpaper.GradientChatWallpaper
import org.thoughtcrime.securesms.wallpaper.SingleColorChatWallpaper

/**
 * Hue's colour system: every chat has one colour, which fills the conversation. It is the colour picked for the
 * chat, or for all chats, and otherwise comes from the chat's avatar colour.
 *
 * In light mode the colour is the background and your bubbles are black. In dark mode the background is a
 * deep shade of the colour and your bubbles take the bright version of it.
 */
object HueColors {

  /** Below this luminance, white reads better than black. */
  private const val DARK_COLOR_LUMINANCE = 0.2

  /** Dark mode's background, and the boxes on it, as lightness and saturation. White has to read on both. */
  private const val DARK_GROUND_LIGHTNESS = 0.19f
  private const val DARK_GROUND_SATURATION = 0.5f
  private const val DARK_BOX_LIGHTNESS = 0.33f
  private const val DARK_BOX_SATURATION = 0.4f
  private const val DARK_REACTION_LIGHTNESS = 0.27f
  private const val DARK_REACTION_SATURATION = 0.45f

  /** Colours with less saturation than this are greys, and stay that way in dark mode. */
  private const val GREY_SATURATION = 0.12f

  private const val INK = 0xFF000000.toInt()

  /** Hue's own colours, offered first in the colour picker. */
  @JvmStatic
  val pickerOptions: List<ChatColors> by lazy {
    AvatarColor.RANDOM_OPTIONS.map { ChatColors.forColor(ChatColors.Id.BuiltIn, it.colorInt()) }
  }

  /** What the chat gets when nothing is picked for it. */
  @JvmStatic
  fun automaticColors(recipient: Recipient): ChatColors {
    val avatarColor = if (recipient.isSelf) AvatarColor.A210 else recipient.avatarColor
    val color = if (avatarColor.colorInt() == Color.TRANSPARENT) AvatarColor.A210.colorInt() else avatarColor.colorInt()
    return ChatColors.forColor(ChatColors.Id.Auto, color)
  }

  /** The chat's colour. It is a gradient if that is what was picked. */
  @JvmStatic
  fun colorsOf(recipient: Recipient): ChatColors {
    return recipient.pickedChatColors ?: automaticColors(recipient)
  }

  /** The same for a settings screen, where no recipient means the default for all chats. */
  @JvmStatic
  fun colorsOf(recipientId: RecipientId?): ChatColors {
    return if (recipientId != null) {
      colorsOf(Recipient.live(recipientId).get())
    } else {
      SignalStore.chatColors.chatColors?.takeUnless { it.id == ChatColors.Id.Auto } ?: automaticSample()
    }
  }

  /** Stands in for "each chat has its own colour" on the settings screens for all chats. */
  @JvmStatic
  fun automaticSample(): ChatColors = ChatColors.forColor(ChatColors.Id.Auto, AvatarColor.A180.colorInt())

  /** The chat's colour as a single colour, as shown in the chat list. */
  @JvmStatic
  @ColorInt
  fun chatColor(recipient: Recipient): Int = colorsOf(recipient).getColors().first()

  /** Black or white, whichever reads better on [color]. */
  @JvmStatic
  @ColorInt
  fun onColor(@ColorInt color: Int): Int {
    return if (ColorUtils.calculateLuminance(color) < DARK_COLOR_LUMINANCE) Color.WHITE else INK
  }

  /** The background of a conversation, used unless the user has picked a wallpaper. */
  @JvmStatic
  fun wallpaper(context: Context, colors: ChatColors): ChatWallpaper {
    val isDark = DynamicTheme.isDarkTheme(context)
    val ground = colors.mapColors { if (isDark) darkShade(it, DARK_GROUND_LIGHTNESS, DARK_GROUND_SATURATION) else it }
    val gradient = ground.linearGradient

    return if (gradient != null) {
      GradientChatWallpaper(gradient.degrees, gradient.colors, gradient.positions, 0f)
    } else {
      SingleColorChatWallpaper(ground.asSingleColor(), 0f)
    }
  }

  /** The colour of the boxes in a conversation: other people's messages, the top bar and the message field. */
  @JvmStatic
  @ColorInt
  fun boxColor(context: Context, recipient: Recipient): Int {
    return if (DynamicTheme.isDarkTheme(context)) {
      darkShade(chatColor(recipient), DARK_BOX_LIGHTNESS, DARK_BOX_SATURATION)
    } else {
      Color.WHITE
    }
  }

  /** The colour of a reaction's box: in dark mode only slightly brighter than the background, so between that and a message. */
  @JvmStatic
  @ColorInt
  fun reactionColor(context: Context, recipient: Recipient): Int {
    return if (DynamicTheme.isDarkTheme(context)) {
      darkShade(chatColor(recipient), DARK_REACTION_LIGHTNESS, DARK_REACTION_SATURATION)
    } else {
      Color.WHITE
    }
  }

  /** Fills the space behind selected text and mentions, with the text's own colour still on top. */
  @JvmStatic
  @ColorInt
  fun selectionColor(context: Context, recipient: Recipient, onOwnBubble: Boolean): Int {
    return when {
      !DynamicTheme.isDarkTheme(context) -> ColorUtils.setAlphaComponent(chatColor(recipient), 0x80)
      onOwnBubble -> ColorUtils.setAlphaComponent(boxColor(context, recipient), 0x66)
      else -> ColorUtils.setAlphaComponent(brighten(chatColor(recipient)), 0x66)
    }
  }

  /** Fills the space behind words found by a search. The text on it has to take [onColor] of this. */
  @JvmStatic
  @ColorInt
  fun searchResultColor(context: Context, recipient: Recipient, onOwnBubble: Boolean): Int {
    return if (onOwnBubble && DynamicTheme.isDarkTheme(context)) boxColor(context, recipient) else brighten(chatColor(recipient))
  }

  /** The text cursor and the handles around selected text. */
  @JvmStatic
  @ColorInt
  fun cursorColor(context: Context, recipient: Recipient): Int {
    return outgoingBubble(context, colorsOf(recipient), overPickedWallpaper = false).getColors().first()
  }

  /** The colour at the top of [wallpaper], if it is one the toolbar can continue. */
  @JvmStatic
  fun topColor(wallpaper: ChatWallpaper?): Int? {
    return when (wallpaper) {
      is SingleColorChatWallpaper -> wallpaper.color
      is GradientChatWallpaper -> wallpaper.colors.first()
      else -> null
    }
  }

  /**
   * The colour of your own bubbles. Over the chat's colour they are black, or bright in dark mode. Over a wallpaper
   * the user has picked, there is no colour behind them, so a picked colour goes on the bubbles instead.
   */
  @JvmStatic
  fun outgoingBubble(context: Context, colors: ChatColors, overPickedWallpaper: Boolean): ChatColors {
    val isDark = DynamicTheme.isDarkTheme(context)

    return if (overPickedWallpaper && colors.id != ChatColors.Id.Auto) {
      colors.mapColors { if (isDark) brighten(it) else deepen(it) }
    } else {
      ChatColors.forColor(ChatColors.Id.Auto, if (isDark) brighten(colors.getColors().first()) else INK)
    }
  }

  private fun ChatColors.mapColors(transform: (Int) -> Int): ChatColors {
    val gradient = linearGradient
    return if (gradient != null) {
      ChatColors.forGradient(id, ChatColors.LinearGradient(gradient.degrees, gradient.colors.map(transform).toIntArray(), gradient.positions))
    } else {
      ChatColors.forColor(id, transform(asSingleColor()))
    }
  }

  /** Lifts a deep colour until black text reads on it. */
  @ColorInt
  private fun brighten(@ColorInt color: Int): Int {
    return if (ColorUtils.calculateLuminance(color) >= DARK_COLOR_LUMINANCE) color else withLightness(color, 0.72f)
  }

  /** Lowers a bright colour until white text reads on it. */
  @ColorInt
  private fun deepen(@ColorInt color: Int): Int {
    return if (ColorUtils.calculateLuminance(color) < DARK_COLOR_LUMINANCE) color else withLightness(color, 0.3f)
  }

  @ColorInt
  private fun darkShade(@ColorInt color: Int, lightness: Float, saturation: Float): Int {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    hsl[1] = if (hsl[1] < GREY_SATURATION) hsl[1] else saturation
    hsl[2] = lightness
    return ColorUtils.HSLToColor(hsl)
  }

  @ColorInt
  private fun withLightness(@ColorInt color: Int, lightness: Float): Int {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    hsl[2] = lightness
    return ColorUtils.HSLToColor(hsl)
  }
}
