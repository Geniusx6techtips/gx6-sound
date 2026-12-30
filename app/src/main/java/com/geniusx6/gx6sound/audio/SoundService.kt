// Tune GX6 — foreground service that keeps the effects alive.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.geniusx6.gx6sound.MainActivity
import com.geniusx6.gx6sound.R

class SoundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        SoundEngine.start(this)
        startForegroundCompat(buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                SoundEngine.setMasterOn(!SoundEngine.masterOn)
                refreshNotification()
            }
            ACTION_STOP -> {
                SoundEngine.setMasterOn(false)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                SoundEngine.start(this)
                refreshNotification()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        // Keep the engine attached only while the service lives; the
        // master switch state is persisted for next start/boot.
        SoundEngine.stop()
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        // Same channel id as before the rename; re-creating with the
        // same id only updates the visible name/description and keeps
        // the user's channel settings.
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Tune GX6",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Tune GX6 tuning active"
                setShowBadge(false)
            }
        )
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggle = PendingIntent.getService(
            this, 1,
            Intent(this, SoundService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 2,
            Intent(this, SoundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val on = SoundEngine.masterOn
        val title = if (on) "Tune GX6 is on" else "Tune GX6 bypassed"
        val text = "${SoundEngine.profile.presetName} · ${SoundEngine.output.label}" +
            if (on) "" else " · original sound"
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sound)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    null, if (on) "Bypass (A/B)" else "Turn on", toggle
                ).build()
            )
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
    }

    private fun refreshNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification())
        GxWidgetProvider.refresh(this)
        GxTileService.requestRefresh(this)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "gx6sound"
        private const val NOTIFICATION_ID = 6106
        const val ACTION_TOGGLE = "com.geniusx6.gx6sound.TOGGLE"
        const val ACTION_STOP = "com.geniusx6.gx6sound.STOP"

        fun start(context: Context) {
            val intent = Intent(context, SoundService::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
