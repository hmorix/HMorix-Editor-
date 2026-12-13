package com.hmorix.editor.feature.audio

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.MediaType
import java.io.File
import java.util.UUID

/** Records reporter voice-over audio directly into app storage as AAC/M4A. */
class VoiceOverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(): Result<File> = runCatching {
        stopSilently()
        val dir = File(context.filesDir, "voiceovers").apply { mkdirs() }
        val file = File(dir, "vo_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44_100)
            setAudioEncodingBitRate(128_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        activeFile = file
        startedAtMs = System.currentTimeMillis()
        file
    }

    fun stopRecording(): MediaAsset? {
        val file = activeFile ?: return null
        val duration = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(500L)
        stopSilently()
        if (!file.exists() || file.length() == 0L) return null
        return MediaAsset(
            id = UUID.randomUUID().toString(),
            displayName = file.name,
            uriString = Uri.fromFile(file).toString(),
            type = MediaType.AUDIO,
            mimeType = "audio/mp4",
            durationMs = duration,
        )
    }

    fun stopSilently() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
