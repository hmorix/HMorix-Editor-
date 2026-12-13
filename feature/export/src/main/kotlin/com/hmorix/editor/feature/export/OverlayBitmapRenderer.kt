package com.hmorix.editor.feature.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.StaticOverlaySettings
import com.hmorix.editor.core.data.BuiltInStudioCatalog
import com.hmorix.editor.core.model.BroadcastOverlays
import com.hmorix.editor.core.model.NewsProject
import java.io.File
import java.io.FileOutputStream

/**
 * Renders studio backdrop images, subsampled overlay PNGs, time-windowed BitmapOverlays,
 * and dynamic broadcast graphics (Headline, Lower Third, Animated Ticker, Timed Subtitles).
 */
@UnstableApi
object OverlayBitmapRenderer {

    fun generateStudioBackgroundFile(
        context: Context,
        presetId: String?,
        width: Int,
        height: Int,
    ): File {
        val preset = BuiltInStudioCatalog.findBackground(presetId)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                preset.primaryColorHex.toInt(),
                preset.secondaryColorHex.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.accentHex.toInt()
            alpha = 34
            strokeWidth = 2f
        }
        val step = (width / 10).coerceAtLeast(48)
        for (x in 0..width step step) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), gridPaint)
        }
        for (y in 0..height step step) {
            canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), gridPaint)
        }

        val outFile = File(context.cacheDir, "studio_bg_${preset.id}_${width}x${height}.png")
        FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bitmap.recycle()
        return outFile
    }

    /** Loads and scales an overlay image using inSampleSize to prevent OOM on Android 9 devices. */
    fun loadScaledBitmap(
        context: Context,
        uriString: String,
        targetWidth: Int,
    ): Bitmap? {
        return runCatching {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            val scaledW = targetWidth.coerceAtLeast(32)
            val sampleOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(boundsOpts.outWidth, scaledW)
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val sampled = BitmapFactory.decodeStream(stream, null, sampleOpts) ?: return null
                val aspect = sampled.height.toFloat() / sampled.width.coerceAtLeast(1).toFloat()
                val scaledH = (scaledW * aspect).toInt().coerceAtLeast(32)
                if (sampled.width == scaledW && sampled.height == scaledH) {
                    sampled
                } else {
                    Bitmap.createScaledBitmap(sampled, scaledW, scaledH, true).also { sampled.recycle() }
                }
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(sourceWidth: Int, targetWidth: Int): Int {
        var inSampleSize = 1
        while (sourceWidth / (inSampleSize * 2) >= targetWidth) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /** Time-bounded static image overlay (Header PNG, Footer PNG, Channel Logo, Media Overlay). */
    class TimedBitmapOverlay(
        private val sourceBitmap: Bitmap,
        private val visibleSettings: StaticOverlaySettings,
        private val startTimeUs: Long,
        private val endTimeUs: Long,
        private val alwaysVisible: Boolean,
    ) : BitmapOverlay() {

        private val hiddenSettings = StaticOverlaySettings.Builder()
            .setAlphaScale(0f)
            .build()

        override fun getBitmap(presentationTimeUs: Long): Bitmap = sourceBitmap

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
            val active = alwaysVisible || presentationTimeUs in startTimeUs..endTimeUs
            return if (active) visibleSettings else hiddenSettings
        }
    }

    /**
     * Dynamic full-frame overlay rendering active Headline, Lower Third,
     * timed Script Subtitles, and animated Scrolling News Ticker per presentation timestamp.
     */
    class DynamicBroadcastGraphicsOverlay(
        private val project: NewsProject,
        private val width: Int,
        private val height: Int,
    ) : BitmapOverlay() {

        private val frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        private val canvas = Canvas(frameBitmap)
        private val overlays: BroadcastOverlays = project.overlays

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timeMs = presentationTimeUs / 1_000L
            canvas.drawColor(0, PorterDuff.Mode.CLEAR)

            val h = overlays.headline
            if (h.enabled && h.text.isNotBlank() &&
                (h.applyThroughoutVideo || timeMs in h.startTimeMs..h.endTimeMs)
            ) {
                drawHeadline(canvas, width, height, overlays)
            }

            val lt = overlays.lowerThird
            if (lt.enabled && lt.title.isNotBlank() && timeMs in lt.startTimeMs..lt.endTimeMs) {
                drawLowerThird(canvas, width, height, overlays)
            }

            if (overlays.ticker.enabled && overlays.ticker.text.isNotBlank()) {
                drawTicker(canvas, width, height, overlays, timeMs)
            }

            if (overlays.subtitlesEnabled) {
                val cue = overlays.scriptCues.firstOrNull { timeMs in it.startTimeMs..it.endTimeMs }
                if (cue != null) {
                    drawSubtitleBar(canvas, width, height, cue.text)
                }
            }
            return frameBitmap
        }
    }

    private fun drawHeadline(
        canvas: Canvas,
        width: Int,
        height: Int,
        overlays: BroadcastOverlays,
    ) {
        val h = overlays.headline
        val top = (height * h.normalizedY).coerceIn(0f, height * 0.85f)
        val barHeight = height * 0.055f
        val rect = RectF(width * 0.04f, top, width * 0.96f, top + barHeight)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = h.backgroundHex.toInt() }
        canvas.drawRoundRect(rect, 12f, 12f, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = h.textHex.toInt()
            textSize = barHeight * 0.48f * h.fontScale
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            h.text,
            rect.centerX(),
            rect.centerY() + textPaint.textSize * 0.35f,
            textPaint,
        )
    }

    private fun drawLowerThird(
        canvas: Canvas,
        width: Int,
        height: Int,
        overlays: BroadcastOverlays,
    ) {
        val lt = overlays.lowerThird
        val top = height * 0.68f
        val rect = RectF(width * 0.05f, top, width * 0.82f, top + height * 0.09f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6111827.toInt() }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lt.accentHex.toInt() }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
        canvas.drawRect(rect.left, rect.top, rect.left + 14f, rect.bottom, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = height * 0.024f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = height * 0.017f
        }
        canvas.drawText(lt.title, rect.left + 28f, rect.top + height * 0.036f, titlePaint)
        canvas.drawText(lt.subtitle, rect.left + 28f, rect.top + height * 0.068f, subPaint)
    }

    private fun drawTicker(
        canvas: Canvas,
        width: Int,
        height: Int,
        overlays: BroadcastOverlays,
        timeMs: Long,
    ) {
        val t = overlays.ticker
        val top = height * t.normalizedY
        val barH = height * 0.042f
        val rect = RectF(0f, top, width.toFloat(), top + barH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.backgroundHex.toInt() }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.accentHex.toInt() }
        canvas.drawRect(rect, bgPaint)

        val badgeRight = width * 0.16f
        val tickerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = t.textHex.toInt()
            textSize = barH * 0.44f
        }
        val textWidth = tickerText.measureText(t.text).coerceAtLeast(width.toFloat())
        val scrollSpan = (width - badgeRight) + textWidth
        val offset = ((timeMs / 1000f) * t.speedPxPerSec) % scrollSpan
        val textX = width - offset

        canvas.save()
        canvas.clipRect(badgeRight, top, width.toFloat(), top + barH)
        canvas.drawText(t.text, textX, top + barH * 0.68f, tickerText)
        canvas.restore()

        canvas.drawRect(0f, top, badgeRight, top + barH, badgePaint)
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = barH * 0.44f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("LIVE", width * 0.03f, top + barH * 0.68f, badgeText)
    }

    private fun drawSubtitleBar(
        canvas: Canvas,
        width: Int,
        height: Int,
        text: String,
    ) {
        val top = height * 0.59f
        val rect = RectF(width * 0.08f, top, width * 0.92f, top + height * 0.06f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB3000000.toInt() }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = height * 0.021f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
    }
}
