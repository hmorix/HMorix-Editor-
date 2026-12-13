package com.hmorix.editor.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Helper to persist read permissions on system-picked URIs across app restarts. */
object PersistableUriHelper {

    fun takeReadPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // Photo Picker or transient providers may not grant persistable permissions.
        }
    }
}
