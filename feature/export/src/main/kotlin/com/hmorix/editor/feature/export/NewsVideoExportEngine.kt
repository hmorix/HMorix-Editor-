package com.hmorix.editor.feature.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.hmorix.editor.core.model.BackgroundScaleMode
import com.hmorix.editor.core.model.BackgroundSourceType
import com.hmorix.editor.core.model.ExportState
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.OverlayImageLayer
import com.hmorix.editor.core.model.TrackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Media3 Transformer rendering pipeline for HMORIX EDITOR.
 * Supports Android 9 (API 28) Movies publishing + MediaScannerConnection and Android 10+ MediaStore,
 * consistent overlays across all clips/loops, image frame-rate setup, and cumulative audio fades.
 */
@UnstableApi
class NewsVideoExportEngine(private val context: Context) {

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private var activeTransformer: Transformer? = null
    private var progressJob: Job? = null

    fun startExport(
        project: NewsProject,
        scope: CoroutineScope,
    ) {
        cancelExport()
        _exportState.value = ExportState.Running(0, "Preparing Media3 composition...")

        val (outWidth, outHeight) = resolveOutputDimensions(project)
        val safeName = sanitizeFileName(project.exportConfig.outputFileName)
        val cacheOutput = File(context.cacheDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val composition = buildComposition(project, outWidth, outHeight)
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(project.exportConfig.videoBitrateMbps.coerceIn(2, 30) * 1_000_000)
                    .build(),
            )
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
            .addListener(
                object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        progressJob?.cancel()
                        scope.launch {
                            val published = publishToGallery(cacheOutput, safeName)
                            if (published != null) {
                                cacheOutput.delete()
                            }
                            _exportState.value = ExportState.Completed(
                                outputUri = published?.first?.toString() ?: Uri.fromFile(cacheOutput).toString(),
                                outputPath = published?.second ?: cacheOutput.absolutePath,
                            )
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        progressJob?.cancel()
                        cacheOutput.delete()
                        _exportState.value = ExportState.Failed(
                            exportException.localizedMessage ?: "Export failed",
                        )
                    }
                },
            )
            .build()

        activeTransformer = transformer
        transformer.start(composition, cacheOutput.absolutePath)

        progressJob = scope.launch {
            val holder = ProgressHolder()
            while (true) {
                delay(250L)
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _exportState.value = ExportState.Running(
                        progressPercent = holder.progress.coerceIn(0, 99),
                        stageLabel = "Rendering video & mixing audio...",
                    )
                } else if (state == Transformer.PROGRESS_STATE_NOT_STARTED) {
                    break
                }
            }
        }
    }

    fun cancelExport() {
        progressJob?.cancel()
        activeTransformer?.cancel()
        activeTransformer = null
        if (_exportState.value is ExportState.Running) {
            _exportState.value = ExportState.Cancelled
        }
    }

    private fun buildComposition(
        project: NewsProject,
        outWidth: Int,
        outHeight: Int,
    ): Composition {
        val visualItems = buildVisualItems(project, outWidth, outHeight)
        val sequences = mutableListOf(EditedMediaItemSequence.Builder(visualItems).build())

        // Voice-Over sequence with persisted project volume
        val voiceOverTrack = project.tracks.firstOrNull { it.type == TrackType.VOICE_OVER }
        val voiceOverClips = voiceOverTrack
            ?.takeIf { !it.muted }
            ?.clips
            .orEmpty()
            .filter { !it.uriString.isNullOrBlank() }

        if (voiceOverClips.isNotEmpty() && project.voiceOverVolume > 0.001f) {
            val voItems = voiceOverClips.map { clip ->
                val voProcessor = FadeAndLoopAudioProcessor(
                    volume = project.voiceOverVolume,
                    totalActiveDurationMs = clip.durationMs.coerceAtLeast(500L),
                )
                EditedMediaItem.Builder(MediaItem.fromUri(clip.uriString.orEmpty()))
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(voProcessor), emptyList()))
                    .build()
            }
            sequences.add(EditedMediaItemSequence.Builder(voItems).build())
        }

        // Looping Background Sound sequence with cumulative segment fade tracking
        val bgAudio = project.brandingConfig.backgroundAudio
        val bgSoundTrackMuted = project.tracks
            .firstOrNull { it.type == TrackType.BACKGROUND_SOUND }
            ?.muted == true

        if (bgAudio.enabled && !bgSoundTrackMuted && !bgAudio.assetUri.isNullOrBlank() && bgAudio.volume > 0.001f) {
            val activeEnd = if (bgAudio.applyThroughoutVideo) project.totalDurationMs else bgAudio.endTimeMs
            val activeDuration = (activeEnd - bgAudio.startTimeMs).coerceAtLeast(500L)
            val trimStart = bgAudio.trimStartMs.coerceAtLeast(0L)
            val trimEnd = bgAudio.trimEndMs.coerceAtLeast(trimStart + 500L)
            val clipLength = (trimEnd - trimStart).coerceAtLeast(500L)

            val repeatCount = if (bgAudio.loopEnabled) {
                ((activeDuration + clipLength - 1) / clipLength).toInt().coerceIn(1, 120)
            } else {
                1
            }

            val loopedAudioItems = List(repeatCount) { loopIndex ->
                val segmentStartMs = loopIndex * clipLength
                val remainingMs = (activeDuration - segmentStartMs).coerceAtLeast(500L)
                val segmentEndTrim = if (bgAudio.loopEnabled && remainingMs < clipLength) {
                    trimStart + remainingMs
                } else {
                    trimEnd
                }

                val mediaItem = MediaItem.Builder()
                    .setUri(bgAudio.assetUri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(trimStart)
                            .setEndPositionMs(segmentEndTrim)
                            .build(),
                    )
                    .build()

                val processor = FadeAndLoopAudioProcessor(
                    volume = bgAudio.volume,
                    totalActiveDurationMs = activeDuration,
                    segmentStartMs = segmentStartMs,
                    fadeInMs = bgAudio.fadeInMs,
                    fadeOutMs = bgAudio.fadeOutMs,
                )

                EditedMediaItem.Builder(mediaItem)
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(processor), emptyList()))
                    .build()
            }
            sequences.add(EditedMediaItemSequence.Builder(loopedAudioItems).build())
        }

        val compositionOverlays = buildCompositionOverlayEffects(project, outWidth, outHeight)
        return Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionOverlays))
            .build()
    }

    private fun buildVisualItems(
        project: NewsProject,
        outWidth: Int,
        outHeight: Int,
    ): List<EditedMediaItem> {
        val presentationLayout = if (project.brandingConfig.background.scaleMode == BackgroundScaleMode.FIT_CONTAIN) {
            Presentation.LAYOUT_SCALE_TO_FIT
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        }
        val normalizePresentation: Effect = Presentation.createForWidthAndHeight(outWidth, outHeight, presentationLayout)
        val targetFps = project.exportConfig.fps.coerceIn(24, 60)

        val mainTrack = project.tracks.firstOrNull { it.type == TrackType.MAIN_VIDEO }
        val mainClips = mainTrack?.clips.orEmpty().filter { !it.uriString.isNullOrBlank() }

        if (mainClips.isNotEmpty()) {
            val muteMainAudio = mainTrack?.muted == true || project.mainVideoVolume <= 0.001f
            return mainClips.map { clip ->
                val mediaItem = MediaItem.Builder()
                    .setUri(clip.uriString.orEmpty())
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.sourceTrimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(clip.sourceTrimEndMs.coerceAtLeast(clip.sourceTrimStartMs + 500L))
                            .build(),
                    )
                    .build()

                val audioProcessors = if (!muteMainAudio) {
                    listOf(
                        FadeAndLoopAudioProcessor(
                            volume = project.mainVideoVolume,
                            totalActiveDurationMs = clip.durationMs.coerceAtLeast(500L),
                        ),
                    )
                } else {
                    emptyList()
                }

                EditedMediaItem.Builder(mediaItem)
                    .setRemoveAudio(muteMainAudio)
                    .setEffects(Effects(audioProcessors, listOf(normalizePresentation)))
                    .build()
            }
        }

        // Background fallback (custom looping background video/image or generated studio preset image)
        val bg = project.brandingConfig.background
        val activeDuration = (if (bg.applyThroughoutVideo) project.totalDurationMs else bg.endTimeMs - bg.startTimeMs)
            .coerceAtLeast(3_000L)

        if (bg.enabled && !bg.assetUri.isNullOrBlank()) {
            val isImage = bg.sourceType == BackgroundSourceType.IMAGE
            if (isImage) {
                val imageItem = MediaItem.Builder()
                    .setUri(bg.assetUri)
                    .setImageDurationMs(activeDuration)
                    .build()
                return listOf(
                    EditedMediaItem.Builder(imageItem)
                        .setFrameRate(targetFps)
                        .setEffects(Effects(emptyList(), listOf(normalizePresentation)))
                        .build(),
                )
            } else {
                val sourceDurationMs = probeVideoDurationMs(bg.assetUri.orEmpty()).coerceAtLeast(1_000L)
                val repeatCount = if (bg.loopEnabled) {
                    ((activeDuration + sourceDurationMs - 1) / sourceDurationMs).toInt().coerceIn(1, 120)
                } else {
                    1
                }
                return List(repeatCount) { idx ->
                    val elapsedMs = idx * sourceDurationMs
                    val remainingMs = (activeDuration - elapsedMs).coerceAtLeast(500L)
                    val clipEndMs = minOf(sourceDurationMs, remainingMs)
                    val videoItem = MediaItem.Builder()
                        .setUri(bg.assetUri)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(0L)
                                .setEndPositionMs(clipEndMs)
                                .build(),
                        )
                        .build()
                    EditedMediaItem.Builder(videoItem)
                        .setRemoveAudio(true)
                        .setEffects(Effects(emptyList(), listOf(normalizePresentation)))
                        .build()
                }
            }
        }

        val studioFile = OverlayBitmapRenderer.generateStudioBackgroundFile(
            context = context,
            presetId = bg.presetId,
            width = outWidth,
            height = outHeight,
        )
        val studioItem = MediaItem.Builder()
            .setUri(Uri.fromFile(studioFile))
            .setImageDurationMs(activeDuration)
            .build()
        return listOf(
            EditedMediaItem.Builder(studioItem)
                .setFrameRate(targetFps)
                .setEffects(Effects(emptyList(), listOf(normalizePresentation)))
                .build(),
        )
    }

    /**
     * Builds composition-wide overlays (Media Overlays, Header PNG, Footer PNG, Channel Logo,
     * and dynamic Headline/Lower Third/Ticker/Timed Subtitles) so they persist across ALL clips and loops.
     */
    private fun buildCompositionOverlayEffects(
        project: NewsProject,
        outWidth: Int,
        outHeight: Int,
    ): List<Effect> {
        val overlays = mutableListOf<TextureOverlay>()

        // 1. User Media Overlays (PiP images)
        project.overlays.mediaOverlays.forEach { item ->
            if (!item.isVideo) {
                OverlayBitmapRenderer.loadScaledBitmap(
                    context = context,
                    uriString = item.uriString,
                    targetWidth = (outWidth * item.scale).toInt(),
                )?.let { bmp ->
                    val settings = StaticOverlaySettings.Builder()
                        .setOverlayFrameAnchor(0f, 0f)
                        .setBackgroundFrameAnchor(
                            normalizedToNdcX(item.normalizedX),
                            normalizedToNdcY(item.normalizedY),
                        )
                        .setAlphaScale(item.opacity)
                        .build()
                    overlays.add(
                        OverlayBitmapRenderer.TimedBitmapOverlay(
                            sourceBitmap = bmp,
                            visibleSettings = settings,
                            startTimeUs = item.startTimeMs * 1_000L,
                            endTimeUs = item.endTimeMs * 1_000L,
                            alwaysVisible = false,
                        ),
                    )
                }
            }
        }

        // 2. Header PNG & Footer PNG
        addBrandingImageOverlay(project.brandingConfig.header, outWidth, overlays)
        addBrandingImageOverlay(project.brandingConfig.footer, outWidth, overlays)

        // 3. Channel logo
        val logo = project.overlays.channelLogo
        if (logo.enabled && !logo.assetUri.isNullOrBlank()) {
            OverlayBitmapRenderer.loadScaledBitmap(
                context = context,
                uriString = logo.assetUri.orEmpty(),
                targetWidth = (outWidth * logo.scale).toInt(),
            )?.let { bmp ->
                val settings = StaticOverlaySettings.Builder()
                    .setOverlayFrameAnchor(0f, 0f)
                    .setBackgroundFrameAnchor(
                        normalizedToNdcX(logo.normalizedX),
                        normalizedToNdcY(logo.normalizedY),
                    )
                    .setAlphaScale(logo.opacity)
                    .build()
                overlays.add(
                    OverlayBitmapRenderer.TimedBitmapOverlay(
                        sourceBitmap = bmp,
                        visibleSettings = settings,
                        startTimeUs = 0L,
                        endTimeUs = project.totalDurationMs * 1_000L,
                        alwaysVisible = true,
                    ),
                )
            }
        }

        // 4. Dynamic Broadcast Graphics (Headline, Lower Third, Scrolling Ticker, Timed Subtitles)
        overlays.add(
            OverlayBitmapRenderer.DynamicBroadcastGraphicsOverlay(
                project = project,
                width = outWidth,
                height = outHeight,
            ),
        )

        return if (overlays.isEmpty()) emptyList() else listOf(OverlayEffect(overlays))
    }

    private fun addBrandingImageOverlay(
        layer: OverlayImageLayer,
        outWidth: Int,
        destination: MutableList<TextureOverlay>,
    ) {
        if (!layer.enabled || !layer.visible || layer.assetUri.isNullOrBlank()) return
        val bmp = OverlayBitmapRenderer.loadScaledBitmap(
            context = context,
            uriString = layer.assetUri.orEmpty(),
            targetWidth = (outWidth * layer.scale).toInt(),
        ) ?: return

        val settings = StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, 0f)
            .setBackgroundFrameAnchor(
                normalizedToNdcX(layer.normalizedX),
                normalizedToNdcY(layer.normalizedY),
            )
            .setAlphaScale(layer.opacity)
            .build()

        destination.add(
            OverlayBitmapRenderer.TimedBitmapOverlay(
                sourceBitmap = bmp,
                visibleSettings = settings,
                startTimeUs = layer.startTimeMs * 1_000L,
                endTimeUs = layer.endTimeMs * 1_000L,
                alwaysVisible = layer.applyThroughoutVideo || layer.persistentDisplay,
            ),
        )
    }

    private fun probeVideoDurationMs(uriString: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(uriString))
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10_000L
        } catch (_: Exception) {
            10_000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun normalizedToNdcX(normalizedX: Float): Float = (normalizedX * 2f - 1f).coerceIn(-1f, 1f)
    private fun normalizedToNdcY(normalizedY: Float): Float = (1f - normalizedY * 2f).coerceIn(-1f, 1f)

    private fun resolveOutputDimensions(project: NewsProject): Pair<Int, Int> {
        val baseW = project.aspectRatio.width
        val baseH = project.aspectRatio.height
        val shortEdge = project.exportConfig.resolution.shortEdge
        return if (baseW <= baseH) {
            val scaledH = (shortEdge.toFloat() * baseH / baseW).toInt()
            shortEdge to (scaledH - (scaledH % 2))
        } else {
            val scaledW = (shortEdge.toFloat() * baseW / baseH).toInt()
            (scaledW - (scaledW % 2)) to shortEdge
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        return cleaned.ifEmpty { "hmorix_news_export" }
    }

    /**
     * Publishes exported MP4 to Movies/HmorixEditor using MediaStore on Android 10+ (API 29+)
     * and Environment.DIRECTORY_MOVIES + MediaScannerConnection on Android 9 (API 28).
     */
    private suspend fun publishToGallery(
        sourceFile: File,
        displayTitle: String,
    ): Pair<Uri, String>? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$displayTitle.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/HmorixEditor")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            return@withContext runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                uri to "Movies/HmorixEditor/$displayTitle.mp4"
            }.getOrNull()
        }

        // Android 9 (API 28) legacy external Movies directory + MediaScannerConnection
        @Suppress("DEPRECATION")
        val moviesRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        val hmorixDir = File(moviesRoot, "HmorixEditor").apply { mkdirs() }
        val destFile = File(hmorixDir, "${displayTitle}_${System.currentTimeMillis()}.mp4")
        val copied = runCatching {
            sourceFile.inputStream().use { input ->
                destFile.outputStream().use { out -> input.copyTo(out) }
            }
            true
        }.getOrDefault(false)
        if (!copied) return@withContext null

        val scannedUri = suspendCancellableCoroutine<Uri?> { continuation ->
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf("video/mp4"),
            ) { _, uri ->
                if (continuation.isActive) {
                    continuation.resume(uri)
                }
            }
        }
        (scannedUri ?: Uri.fromFile(destFile)) to destFile.absolutePath
    }
}
