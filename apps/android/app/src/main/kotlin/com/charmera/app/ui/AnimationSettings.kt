package com.charmera.app.ui

import android.content.Context
import android.provider.Settings

/** Whether animations are turned off in Android's settings. */
internal fun areAnimationsOff(context: Context): Boolean =
  Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
