/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.conversation

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Hue's own settings. They are in a file of their own, apart from Signal's settings, so Signal's own backups don't include them.
 */
object HuePreferences {

  private const val FILE = "hue"
  private const val LARGE_NEWEST_MESSAGE = "large_newest_message"
  private const val APP_FONT = "app_font"

  /** Whether the newest message in a chat may be large, as described in HUE.md. */
  fun isNewestMessageLarge(context: Context): Boolean = preferences(context).getBoolean(LARGE_NEWEST_MESSAGE, true)

  fun setNewestMessageLarge(context: Context, isLarge: Boolean) {
    preferences(context).edit { putBoolean(LARGE_NEWEST_MESSAGE, isLarge) }
  }

  /** Whether the app is in its own typeface, rather than the phone's. Change it with HueFontSwitch, which also updates the open screens. */
  fun isAppFontOn(context: Context): Boolean = preferences(context).getBoolean(APP_FONT, true)

  fun setAppFontOn(context: Context, isOn: Boolean) {
    preferences(context).edit { putBoolean(APP_FONT, isOn) }
  }

  private fun preferences(context: Context): SharedPreferences {
    return context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
  }
}
