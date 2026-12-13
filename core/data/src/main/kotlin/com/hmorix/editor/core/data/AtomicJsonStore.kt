package com.hmorix.editor.core.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Thread-safe atomic JSON file store backed by app-private filesDir.
 * Avoids partial writes by serializing to a sibling temp file before renaming.
 */
internal class AtomicJsonStore<T>(
    private val context: Context,
    private val fileName: String,
    private val serializer: KSerializer<T>,
    private val defaultValue: () -> T,
) {
    private val mutex = Mutex()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun read(): T = mutex.withLock {
        withContext(Dispatchers.IO) {
            val file = File(context.filesDir, fileName)
            if (!file.exists()) return@withContext defaultValue()
            runCatching {
                json.decodeFromString(serializer, file.readText())
            }.getOrElse { defaultValue() }
        }
    }

    suspend fun write(value: T) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val target = File(context.filesDir, fileName)
            val tmp = File(context.filesDir, "$fileName.tmp")
            tmp.writeText(json.encodeToString(serializer, value))
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }
}
