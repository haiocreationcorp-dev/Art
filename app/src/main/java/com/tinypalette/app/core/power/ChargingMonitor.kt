package com.tinypalette.app.core.power

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Knows whether the tablet is plugged in (SPEC C-1/C-2). The battery broadcast is sticky and needs
 * no permission. Compose reads [charging]; [onChanged] lets the activity flush the painting first.
 */
class ChargingMonitor(private val context: Context, private val onChanged: (Boolean) -> Unit) {
    var charging by mutableStateOf(false)
        private set

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) = apply(intent)
    }
    private var registered = false

    fun start() {
        if (registered) return
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        registered = true
        if (sticky != null) apply(sticky, notify = false)
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun apply(intent: Intent, notify: Boolean = true) {
        val plugged = isPlugged(intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
        if (plugged == charging) return
        if (notify) onChanged(plugged) // flush first, then show the lock (C-3)
        charging = plugged
    }

    companion object {
        /** AC, USB or wireless (any non-zero plug source). */
        fun isPlugged(extraPlugged: Int): Boolean = extraPlugged != 0
    }
}
