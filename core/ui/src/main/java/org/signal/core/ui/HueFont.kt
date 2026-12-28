/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.core.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.res.ResourcesCompat

/**
 * Hue: whether the app's text is in its own typeface or in the phone's.
 *
 * Compose reads [isAppFontOn]. Layouts and styles use the hueFont attributes, which [applyTo] sets on a theme. Code that
 * needs a [Typeface] calls [getTypeface].
 */
object HueFont {

  enum class Weight(val value: Int, @FontRes val font: Int) {
    REGULAR(400, R.font.hue_regular),
    MEDIUM(500, R.font.hue_medium),
    BOLD(700, R.font.hue_bold)
  }

  var isAppFontOn: Boolean by mutableStateOf(true)

  fun applyTo(theme: Resources.Theme) {
    theme.applyStyle(if (isAppFontOn) R.style.ThemeOverlay_Hue_AppFont else R.style.ThemeOverlay_Hue_SystemFont, true)
  }

  /** The platform caches these, so asking again is cheap. */
  @JvmStatic
  fun getTypeface(context: Context, weight: Weight): Typeface? {
    return when {
      // Made the way a view with a font and a weight makes it. Replies got theirs so, and kept it after a change of font on a Samsung phone
      isAppFontOn && Build.VERSION.SDK_INT >= 28 -> Typeface.create(ResourcesCompat.getFont(context, R.font.hue), weight.value, false)
      isAppFontOn -> ResourcesCompat.getFont(context, weight.font)
      Build.VERSION.SDK_INT >= 28 -> Typeface.create(Typeface.DEFAULT, weight.value, false)
      weight == Weight.BOLD -> Typeface.DEFAULT_BOLD
      weight == Weight.MEDIUM -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
      else -> Typeface.DEFAULT
    }
  }
}
