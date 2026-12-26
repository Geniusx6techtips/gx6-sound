// GX6 Sound — restart after reboot when the master switch was left on.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.geniusx6.gx6sound.data.Prefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED &&
            intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val prefs = Prefs(context)
        if (prefs.masterOn && prefs.startOnBoot) {
            runCatching { SoundService.start(context) }
        }
    }
}
