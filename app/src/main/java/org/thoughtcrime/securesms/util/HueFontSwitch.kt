/*
 * Hue: styling additions to Signal for Android.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.annotation.MainThread
import org.signal.core.ui.HueFont
import org.thoughtcrime.securesms.conversation.HuePreferences
import java.util.WeakHashMap

/**
 * Hue: puts every screen in the typeface chosen under Settings > Appearance, and reopens the screens that are already
 * there when the choice changes.
 */
object HueFontSwitch : Application.ActivityLifecycleCallbacks {

  /** Whether each open activity was created with the app's own typeface. */
  private val createdWithAppFont = WeakHashMap<Activity, Boolean>()
  private val resumedActivities = WeakHashMap<Activity, Unit>()

  /** An activity in the old typeface may have prepared message views, which must not be used in the new one. */
  private var hasOutdatedViews = false

  @JvmStatic
  fun initialize(application: Application) {
    HueFont.isAppFontOn = HuePreferences.isAppFontOn(application)
    HueFont.applyTo(application.theme)
    application.registerActivityLifecycleCallbacks(this)
  }

  @MainThread
  fun setAppFontOn(application: Application, isOn: Boolean) {
    if (isOn == HueFont.isAppFontOn) {
      return
    }

    HuePreferences.setAppFontOn(application, isOn)
    HueFont.isAppFontOn = isOn
    HueFont.applyTo(application.theme)
    resumedActivities.keys.toList().forEach { recreateIfOutdated(it) }
  }

  private fun recreateIfOutdated(activity: Activity) {
    if (createdWithAppFont[activity] != HueFont.isAppFontOn && !activity.isFinishing) {
      hasOutdatedViews = true
      activity.recreate()
    }
  }

  /** Comes from Activity.onCreate, so before the activity has any views. */
  override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
    createdWithAppFont[activity] = HueFont.isAppFontOn
    HueFont.applyTo(activity.theme)

    if (hasOutdatedViews) {
      hasOutdatedViews = false
      CachedInflater.from(activity).clear()
    }
  }

  override fun onActivityResumed(activity: Activity) {
    resumedActivities[activity] = Unit
    recreateIfOutdated(activity)
  }

  override fun onActivityPaused(activity: Activity) {
    resumedActivities.remove(activity)
  }

  override fun onActivityStarted(activity: Activity) = Unit
  override fun onActivityStopped(activity: Activity) = Unit
  override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
  override fun onActivityDestroyed(activity: Activity) = Unit
}
