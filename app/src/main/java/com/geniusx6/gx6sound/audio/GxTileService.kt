// GX6 Sound — Quick Settings tile: one-tap on/bypass from the shade.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.geniusx6.gx6sound.R
import com.geniusx6.gx6sound.data.Prefs

class GxTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = Prefs(this)
        val nowOn = !prefs.masterOn
        prefs.masterOn = nowOn
        SoundEngine.start(this)
        SoundEngine.setMasterOn(nowOn)
        if (nowOn) runCatching { SoundService.start(this) }
        GxWidgetProvider.refresh(this)
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val on = Prefs(this).masterOn
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "GX6 Sound"
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = if (on) "On" else "Bypassed"
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_sound)
        tile.contentDescription =
            if (on) "GX6 Sound on. Tap to bypass." else "GX6 Sound bypassed. Tap to turn on."
        tile.updateTile()
    }

    companion object {
        /** Ask Android to refresh the tile after a toggle elsewhere. */
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, GxTileService::class.java)
                )
            }
        }
    }
}
