package com.kishore.snapforward

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore

private const val WATCHING_CHANNEL = "watching"
private const val WATCHING_ID = 1
private const val STOP = "com.kishore.snapforward.STOP"

/**
 * Runs while the user is watching. Its quiet notification is what keeps the phone from stopping it.
 * The media store tells it about every change; each new Snapchat file gets an offer to send to the clone.
 */
class WatchService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val offerNew = Runnable { Snaps(this).takeNew().forEach { offerToClone(this, it) } }

    // Snapchat adds its file and marks it finished a moment later: that is two changes, so wait for the last.
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            handler.removeCallbacks(offerNew)
            handler.postDelayed(offerNew, 1500)
        }
    }

    override fun onCreate() {
        startForeground(WATCHING_ID, watchingNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .forEach { contentResolver.registerContentObserver(it, true, observer) }
        offerNew.run() // Catches a snap saved while the service was not running.
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != STOP) return START_STICKY
        setWanted(this, false)
        stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() = contentResolver.unregisterContentObserver(observer)

    override fun onBind(intent: Intent?): IBinder? = null

    private fun watchingNotification(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(WATCHING_CHANNEL, "Watching", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 0, Intent(this, WatchService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, WATCHING_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Watching for snaps")
            .setContentText("Each snap Snapchat saves gets a send-to-clone offer")
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .setOngoing(true)
            .build()
    }

    companion object {
        fun start(context: Context) = context.startForegroundService(Intent(context, WatchService::class.java))

        fun stop(context: Context) = context.stopService(Intent(context, WatchService::class.java))

        fun wanted(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("watching", false)

        fun setWanted(context: Context, on: Boolean) =
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putBoolean("watching", on).apply()
    }
}

/** After the phone starts, the service starts again if the user left it on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && WatchService.wanted(context)) WatchService.start(context)
    }
}
