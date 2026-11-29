package com.tinypalette.app.core.kiosk

import android.app.Activity
import android.app.ActivityManager
import android.content.Context

/**
 * Screen pinning / Lock Task. Without device-owner provisioning Android shows its own
 * "screen pinning" confirmation; the Parent Gate protects the toggle inside the app.
 */
object KioskManager {

    fun isLocked(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    fun lock(activity: Activity) {
        runCatching { activity.startLockTask() }
    }

    fun unlock(activity: Activity) {
        runCatching { activity.stopLockTask() }
    }
}
