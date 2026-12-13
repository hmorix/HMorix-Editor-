package com.hmorix.editor.feature.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.hmorix.editor.core.data.PersistableUriHelper
import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Inspects picked Android document/media URIs and extracts duration, dimensions,
 * display name, and MIME type without loading entire files into memory.
 */
object MediaImporter {

    suspend fun inspectPickedUri(
        context: Context,
        uri: Uri,
        requestedType: MediaType,
    ): MediaAsset = withContext(Dispatchers.IO) {
        PersistableUriHelper.takeReadPermission(context, uri)
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val displayName = queryDisplayName(context, uri) ?: "${requestedType.name.lowercase()}_${System.currentTimeMillis()}"

        var durationMs = 0L
        var width = 0
        var height = 0

        if (requestedType == MediaType.VIDEO || requestedType == MediaType.AUDIO || requestedType == MediaType.ANIMATED_BACKGROUND) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            } catch (_: Exception) {
                // Keep zero fallback when codec/container metadata isn't readable directly.
            } finally {
                runCatching { retriever.release() }
            }
        }

        MediaAsset(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            uriString = uri.toString(),
            type = requestedType,
            mimeType = mime,
            durationMs = durationMs,
            width = width,
            height = height,
            isBuiltIn = false,
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }
}
