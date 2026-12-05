package com.kishore.snapforward

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent

private const val CHANNEL = "snaps"

/** A notification for a saved snap. Its tap opens the share sheet: "Snapchat" and "Snapchat (2)", the clone. */
fun offerToClone(context: Context, snap: Snap) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel(CHANNEL, "Saved snaps", NotificationManager.IMPORTANCE_HIGH))

    val share = Intent(Intent.ACTION_SEND)
        .setType(snap.mime)
        .setPackage(SNAPCHAT)
        .putExtra(Intent.EXTRA_STREAM, snap.uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    share.clipData = ClipData.newRawUri("", snap.uri)
    val tap = PendingIntent.getActivity(context, snap.id.toInt(), share, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    val notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_menu_share)
        .setContentTitle("Snap saved")
        .setContentText("Tap to send it to the clone")
        .setContentIntent(tap)
        .setAutoCancel(true)
        .build()
    manager.notify(snap.id.toInt(), notification)
}
