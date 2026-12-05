package com.kishore.snapforward

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore.MediaColumns

const val SNAPCHAT = "com.snapchat.android"

// Snapchat saves here. The owner column cannot be used: Android hides other apps' owners from a query.
private const val SNAPCHAT_FOLDER = "DCIM/Snapchat/"

private val COLLECTIONS = listOf(
    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
    android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
)

class Snap(val id: Long, val uri: Uri, val mime: String)

/** Snaps that Snapchat saved to the phone's media store since the last call. */
class Snaps(context: Context) {
    private val resolver = context.contentResolver
    private val seen = context.getSharedPreferences("seen", Context.MODE_PRIVATE)

    /** Start from now: snaps saved before this call are not offered. */
    fun markAllSeen() {
        seen.edit().apply { COLLECTIONS.forEach { putLong(it.toString(), newestId(it)) } }.apply()
    }

    fun takeNew(): List<Snap> = COLLECTIONS.flatMap { collection ->
        val found = savedBySnapchat(collection, after = seen.getLong(collection.toString(), 0))
        found.maxOfOrNull { it.id }?.let { seen.edit().putLong(collection.toString(), it).apply() }
        found
    }

    // Only the ids of files found in Snapchat's folder move the mark. A file Snapchat is still writing is
    // not listed yet, and it must not be skipped when it is finished.
    private fun savedBySnapchat(collection: Uri, after: Long): List<Snap> {
        val columns = arrayOf(MediaColumns._ID, MediaColumns.MIME_TYPE)
        val where = "${MediaColumns._ID} > ? AND ${MediaColumns.RELATIVE_PATH} = ?"
        resolver.query(collection, columns, where, arrayOf("$after", SNAPCHAT_FOLDER), "${MediaColumns._ID} ASC")!!.use { rows ->
            return buildList {
                while (rows.moveToNext()) {
                    val id = rows.getLong(0)
                    add(Snap(id, ContentUris.withAppendedId(collection, id), rows.getString(1)))
                }
            }
        }
    }

    private fun newestId(collection: Uri): Long {
        resolver.query(collection, arrayOf(MediaColumns._ID), null, null, "${MediaColumns._ID} DESC")!!.use { rows ->
            return if (rows.moveToFirst()) rows.getLong(0) else 0
        }
    }
}
