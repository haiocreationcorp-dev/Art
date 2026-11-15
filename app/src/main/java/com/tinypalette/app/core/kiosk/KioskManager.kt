package com.tinypalette.app.core.kiosk

import android.app.Activity
import android.content.Context
import android.os.Build

/**
 * Manages Kiosk / Screen Pinning / Lock Task Mode.
 * Ensures kids cannot exit the coloring app or access settings/browser without parent authorization.
 */
object KioskManager {

    fun startKioskMode(activity: Activity) {
        try {
            activity.startLockTask()
        } catch (e: Exception) {
            // LockTask requires either Device Owner or Screen Pinning prompt
        }
    }

    fun stopKioskMode(activity: Activity) {
        try {
            activity.stopLockTask()
        } catch (e: Exception) {
            // Stop lock task
        }
    }

    fun isKioskSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
    }
}
