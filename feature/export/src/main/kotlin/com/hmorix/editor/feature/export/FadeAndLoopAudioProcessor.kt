package com.hmorix.editor.feature.export

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

/**
 * Media3 AudioProcessor providing smooth per-sample volume scaling,
 * cumulative fade-in across the entire track start, and end-of-track fade-out
 * without restarting fade-in on repeated loop segments.
 */
@UnstableApi
class FadeAndLoopAudioProcessor(
    private val volume: Float,
    private val totalActiveDurationMs: Long,
    private val segmentStartMs: Long = 0L,
    private val fadeInMs: Long = 0L,
    private val fadeOutMs: Long = 0L,
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
    }

    override fun onReset() {
        processedFrames = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        val totalFrames = (totalActiveDurationMs * sampleRate) / 1000L
        val segmentStartFrames = (segmentStartMs * sampleRate) / 1000L
        val fadeInFrames = (fadeInMs * sampleRate) / 1000L
        val fadeOutFrames = (fadeOutMs * sampleRate) / 1000L

        while (inputBuffer.remaining() >= 2 * channels) {
            val globalFrame = segmentStartFrames + processedFrames
            val gain = computeGain(globalFrame, totalFrames, fadeInFrames, fadeOutFrames)
            for (ch in 0 until channels) {
                val sample = inputBuffer.short
                val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(scaled.toShort())
            }
            processedFrames++
        }

        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }

    private fun computeGain(
        globalFrame: Long,
        totalFrames: Long,
        fadeInFrames: Long,
        fadeOutFrames: Long,
    ): Float {
        var envelope = volume.coerceIn(0f, 1.5f)
        if (fadeInFrames > 0L && globalFrame < fadeInFrames) {
            envelope *= (globalFrame.toFloat() / fadeInFrames.toFloat()).coerceIn(0f, 1f)
        }
        if (fadeOutFrames > 0L && totalFrames > fadeOutFrames) {
            val framesRemaining = (totalFrames - globalFrame).coerceAtLeast(0L)
            if (framesRemaining < fadeOutFrames) {
                envelope *= (framesRemaining.toFloat() / fadeOutFrames.toFloat()).coerceIn(0f, 1f)
            }
        }
        return envelope
    }
}
