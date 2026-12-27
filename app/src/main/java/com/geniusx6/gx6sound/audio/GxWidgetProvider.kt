// GX6 Sound — home-screen widget: tap to toggle on/bypass.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.geniusx6.gx6sound.R
import com.geniusx6.gx6sound.data.Prefs

class GxWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        ids.forEach { id -> manager.updateAppWidget(id, buildViews(context)) }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        if (intent?.action == ACTION_TOGGLE) {
            val prefs = Prefs(context)
            val nowOn = !prefs.masterOn
            prefs.masterOn = nowOn
            SoundEngine.start(context)
            SoundEngine.setMasterOn(nowOn)
            if (nowOn) runCatching { SoundService.start(context) }
            refresh(context)
            GxTileService.requestRefresh(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.geniusx6.gx6sound.WIDGET_TOGGLE"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GxWidgetProvider::class.java)
            )
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context))
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val on = Prefs(context).masterOn
            val views = RemoteViews(context.packageName, R.layout.widget_gx6)
            views.setTextViewText(
                R.id.widget_state,
                if (on) "GX6 ON" else "BYPASSED"
            )
            views.setTextViewText(
                R.id.widget_hint,
                if (on) "Tap for original sound" else "Tap for GX6 tuning"
            )
            val toggle = PendingIntent.getBroadcast(
                context, 6107,
                Intent(context, GxWidgetProvider::class.java)
                    .setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, toggle)
            return views
        }
    }
}
