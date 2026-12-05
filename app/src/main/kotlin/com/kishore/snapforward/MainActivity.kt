package com.kishore.snapforward

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

private val PERMISSIONS = arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.POST_NOTIFICATIONS)

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var toggle: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        toggle = Button(this).apply { setOnClickListener { if (WatchService.wanted(context)) stopWatching() else startWatching() } }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(status)
            addView(toggle)
        })
    }

    override fun onResume() {
        super.onResume()
        if (WatchService.wanted(this)) WatchService.start(this) // After an app update the phone has stopped it.
        show()
    }

    private fun startWatching() {
        if (PERMISSIONS.any { checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(PERMISSIONS, 0)
            return
        }
        Snaps(this).markAllSeen()
        WatchService.start(this)
        setWatching(true)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) startWatching() else show()
    }

    private fun stopWatching() {
        WatchService.stop(this)
        setWatching(false)
    }

    private fun setWatching(on: Boolean) {
        WatchService.setWanted(this, on)
        show()
    }

    private fun show() {
        val on = WatchService.wanted(this)
        status.text = if (on) "Watching for snaps saved by Snapchat.\nEach one gets a notification." else "Not watching."
        toggle.text = if (on) "Stop" else "Start watching"
    }
}
