package com.spotifry.music.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.spotifry.music.R

/**
 * Keeps the app running while songs save. Without it the phone freezes the app as soon as another app opens,
 * and a save in progress (a lossless one takes minutes) times out and fails.
 */
class SavingService : Service() {
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val note = note(this, intent?.getIntExtra(COUNT, 1) ?: 1)
        ServiceCompat.startForeground(this, ID, note, if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) { running = false; stopSelf() } // Android 15 caps data transfer at 6 h a day

    companion object {
        private const val ID = 7301
        private const val CHANNEL = "saving"
        private const val COUNT = "count"
        @Volatile private var running = false

        /** Shows how many songs are left; [count] 0 ends it. Saves start from a tap, with the app on screen, where Android allows the start. */
        fun update(context: Context, count: Int) {
            val intent = Intent(context, SavingService::class.java)
            when {
                count == 0 -> if (running) { running = false; context.stopService(intent) }
                running -> context.getSystemService(NotificationManager::class.java).notify(ID, note(context, count))
                else -> try {
                    ContextCompat.startForegroundService(context, intent.putExtra(COUNT, count))
                    running = true
                } catch (_: Exception) { } // started from the background (a restore): the saves still run, just without the guard
            }
        }

        private fun note(context: Context, count: Int): android.app.Notification {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "Saving songs", NotificationManager.IMPORTANCE_LOW))
            val open = PendingIntent.getActivity(context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(if (count == 1) "Saving 1 song" else "Saving $count songs")
                .setOngoing(true).setSilent(true).setContentIntent(open)
                .build()
        }
    }
}
