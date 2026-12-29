/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.core.util

import android.content.res.Configuration
import android.content.res.Resources
import android.util.DisplayMetrics
import kotlin.math.roundToInt

/**
 * Hue: draws the whole app a little smaller than Signal, by telling its screens that the display is less dense than it is.
 *
 * [applyTo] does that for layouts and Compose. Code that converts dp without a context has to use [density] and
 * [scaledDensity] instead of the system's, or its sizes don't match the rest of the screen.
 */
object HueScale {

  /** The size of everything, compared to Signal. */
  private const val SCALE = 0.92f

  private val systemMetrics: DisplayMetrics
    get() = Resources.getSystem().displayMetrics

  @JvmStatic
  val density: Float
    get() = scale(systemMetrics.densityDpi) / DisplayMetrics.DENSITY_DEFAULT.toFloat()

  @JvmStatic
  val scaledDensity: Float
    get() = systemMetrics.scaledDensity * ratio

  /** The size of something in this app, compared to the same number of dp elsewhere on the phone. */
  @JvmStatic
  val ratio: Float
    get() = density / systemMetrics.density

  /** [configuration] has to be a full one, straight from the system. */
  @JvmStatic
  fun applyTo(configuration: Configuration) {
    val original = configuration.densityDpi
    if (original == Configuration.DENSITY_DPI_UNDEFINED) {
      return
    }

    val scaled = scale(original)
    configuration.densityDpi = scaled
    // The window keeps its size in pixels, so it measures more dp
    configuration.screenWidthDp = configuration.screenWidthDp * original / scaled
    configuration.screenHeightDp = configuration.screenHeightDp * original / scaled
    configuration.smallestScreenWidthDp = configuration.smallestScreenWidthDp * original / scaled
  }

  /** The size in pixels of one of Android's own dimensions, such as the height of the status bar, which doesn't shrink with the app. */
  @JvmStatic
  fun systemDimensionPixelSize(resources: Resources, id: Int): Int {
    return (resources.getDimension(id) * systemMetrics.density / resources.displayMetrics.density).roundToInt()
  }

  private fun scale(densityDpi: Int): Int = (densityDpi * SCALE).roundToInt()
}
