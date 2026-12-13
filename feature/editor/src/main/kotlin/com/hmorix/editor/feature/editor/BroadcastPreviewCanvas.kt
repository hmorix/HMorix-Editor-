package com.hmorix.editor.feature.editor

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.hmorix.editor.core.data.BuiltInStudioCatalog
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.model.BackgroundScaleMode
import com.hmorix.editor.core.model.BackgroundSourceType
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.OverlayImageLayer
import com.hmorix.editor.core.model.PresenterLayoutMode
import com.hmorix.editor.core.model.TrackType
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/**
 * Live broadcast preview canvas using Media3 ExoPlayer for seamless looping background/video
 * playback and normalized Compose overlays aligned with Media3 Transformer export coordinates.
 */
@Composable
fun BroadcastPreviewCanvas(
    project: NewsProject,
    playheadMs: Long,
    isPlaying: Boolean,
    mainVideoVolume: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val aspect = project.aspectRatio.width.toFloat() / project.aspectRatio.height.toFloat()

    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    val bgAudioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    val mainTrack = project.tracks.firstOrNull { it.type == TrackType.MAIN_VIDEO }
    val mainClipUri = mainTrack
        ?.clips
        ?.firstOrNull { !it.uriString.isNullOrBlank() }
        ?.uriString
    val mainTrackMuted = mainTrack?.muted == true

    val bgLayer = project.brandingConfig.background
    val bgVideoUri = if (bgLayer.enabled && bgLayer.sourceType == BackgroundSourceType.VIDEO) bgLayer.assetUri else null
    val activeVideoUri = mainClipUri ?: bgVideoUri

    LaunchedEffect(activeVideoUri, bgLayer.loopEnabled) {
        if (activeVideoUri != null) {
            videoPlayer.setMediaItem(MediaItem.fromUri(activeVideoUri))
            videoPlayer.repeatMode = if (mainClipUri == null && bgLayer.loopEnabled) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            videoPlayer.prepare()
        } else {
            videoPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(mainVideoVolume, mainTrackMuted, mainClipUri) {
        videoPlayer.volume = if (mainClipUri == null || mainTrackMuted) 0f else mainVideoVolume.coerceIn(0f, 1f)
    }

    val bgAudio = project.brandingConfig.backgroundAudio
    LaunchedEffect(bgAudio.enabled, bgAudio.assetUri, bgAudio.trimStartMs, bgAudio.trimEndMs, bgAudio.loopEnabled) {
        if (bgAudio.enabled && !bgAudio.assetUri.isNullOrBlank()) {
            val item = MediaItem.Builder()
                .setUri(bgAudio.assetUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(bgAudio.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(bgAudio.trimEndMs.coerceAtLeast(bgAudio.trimStartMs + 500L))
                        .build(),
                )
                .build()
            bgAudioPlayer.setMediaItem(item)
            bgAudioPlayer.repeatMode = if (bgAudio.loopEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            bgAudioPlayer.prepare()
        } else {
            bgAudioPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(bgAudio.volume) {
        bgAudioPlayer.volume = bgAudio.volume.coerceIn(0f, 1f)
    }

    LaunchedEffect(isPlaying, activeVideoUri, bgAudio.enabled) {
        if (isPlaying) {
            if (activeVideoUri != null) videoPlayer.play()
            if (bgAudio.enabled && !bgAudio.assetUri.isNullOrBlank()) bgAudioPlayer.play()
        } else {
            videoPlayer.pause()
            bgAudioPlayer.pause()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            bgAudioPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(10.dp))
                .border(BorderStroke(1.dp, HmorixColors.Border), RoundedCornerShape(10.dp))
                .background(Color.Black)
                .clipToBounds(),
        ) {
            val canvasW = constraints.maxWidth.toFloat()
            val canvasH = constraints.maxHeight.toFloat()

            // 1. News Background Layer
            if (bgLayer.enabled && isWithinWindow(playheadMs, bgLayer.startTimeMs, bgLayer.endTimeMs, bgLayer.applyThroughoutVideo)) {
                if (bgLayer.sourceType == BackgroundSourceType.IMAGE && !bgLayer.assetUri.isNullOrBlank()) {
                    AsyncImage(
                        model = bgLayer.assetUri,
                        contentDescription = "News Background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = if (bgLayer.scaleMode == BackgroundScaleMode.FILL_CROP) ContentScale.Crop else ContentScale.Fit,
                    )
                } else if (bgLayer.sourceType != BackgroundSourceType.VIDEO || bgLayer.assetUri.isNullOrBlank()) {
                    StudioBackgroundPreview(presetId = bgLayer.presetId)
                }
            }

            // 2. Active Media3 ExoPlayer Surface (Main video or looping background video)
            if (activeVideoUri != null) {
                val presenter = project.presenterConfig
                val boxModifier = when {
                    mainClipUri == null -> Modifier.fillMaxSize()
                    !presenter.enabled -> Modifier.fillMaxSize().alpha(0f)
                    presenter.layoutMode == PresenterLayoutMode.FULL_SCREEN -> Modifier.fillMaxSize()
                    presenter.layoutMode == PresenterLayoutMode.PIP_BOTTOM_RIGHT -> Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 72.dp)
                        .fillMaxWidth(0.38f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(8.dp))
                    presenter.layoutMode == PresenterLayoutMode.PIP_BOTTOM_LEFT -> Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 72.dp)
                        .fillMaxWidth(0.38f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(8.dp))
                    presenter.layoutMode == PresenterLayoutMode.STUDIO_SPLIT -> Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                    else -> Modifier.fillMaxSize()
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            player = videoPlayer
                        }
                    },
                    modifier = boxModifier,
                )
            }

            // 3. Media Overlays (PiP photos/graphics)
            project.overlays.mediaOverlays.forEach { overlay ->
                if (!overlay.isVideo && playheadMs in overlay.startTimeMs..overlay.endTimeMs) {
                    CenteredNormalizedImageOverlay(
                        uriString = overlay.uriString,
                        contentDescription = overlay.displayName,
                        normalizedX = overlay.normalizedX,
                        normalizedY = overlay.normalizedY,
                        scale = overlay.scale,
                        opacity = overlay.opacity,
                        canvasW = canvasW,
                        canvasH = canvasH,
                    )
                }
            }

            // 4. Independent Header PNG & Footer PNG
            PreviewBrandingImageOverlay(
                layer = project.brandingConfig.header,
                playheadMs = playheadMs,
                canvasW = canvasW,
                canvasH = canvasH,
            )
            PreviewBrandingImageOverlay(
                layer = project.brandingConfig.footer,
                playheadMs = playheadMs,
                canvasW = canvasW,
                canvasH = canvasH,
            )

            // 5. Channel Logo
            val logo = project.overlays.channelLogo
            if (logo.enabled && !logo.assetUri.isNullOrBlank()) {
                CenteredNormalizedImageOverlay(
                    uriString = logo.assetUri.orEmpty(),
                    contentDescription = "Channel Logo",
                    normalizedX = logo.normalizedX,
                    normalizedY = logo.normalizedY,
                    scale = logo.scale,
                    opacity = logo.opacity,
                    canvasW = canvasW,
                    canvasH = canvasH,
                )
            }

            // 6. Headline Banner
            val headline = project.overlays.headline
            if (headline.enabled && headline.text.isNotBlank() &&
                isWithinWindow(playheadMs, headline.startTimeMs, headline.endTimeMs, headline.applyThroughoutVideo)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (maxHeight * headline.normalizedY), start = 10.dp, end = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(headline.backgroundHex))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = headline.text,
                        color = Color(headline.textHex),
                        fontWeight = FontWeight.Bold,
                        fontSize = (13 * headline.fontScale).sp,
                        maxLines = 1,
                    )
                }
            }

            // 7. Subtitles
            if (project.overlays.subtitlesEnabled) {
                val activeCue = project.overlays.scriptCues.firstOrNull { playheadMs in it.startTimeMs..it.endTimeMs }
                if (activeCue != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 110.dp, start = 16.dp, end = 16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(activeCue.text, color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            // 8. Lower Third
            val lowerThird = project.overlays.lowerThird
            if (lowerThird.enabled && playheadMs in lowerThird.startTimeMs..lowerThird.endTimeMs) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 58.dp, end = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xE6111827)),
                ) {
                    Box(modifier = Modifier.width(5.dp).background(Color(lowerThird.accentHex)))
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(lowerThird.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(lowerThird.subtitle, color = Color(0xFFCBD5E1), fontSize = 9.sp)
                    }
                }
            }

            // 9. Animated Scrolling News Ticker
            val ticker = project.overlays.ticker
            if (ticker.enabled && ticker.text.isNotBlank()) {
                ScrollingTickerBar(
                    text = ticker.text,
                    bgColor = Color(ticker.backgroundHex),
                    textColor = Color(ticker.textHex),
                    accentColor = Color(ticker.accentHex),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StudioBackgroundPreview(presetId: String?) {
    val preset = BuiltInStudioCatalog.findBackground(presetId)
    val transition = rememberInfiniteTransition(label = "studio_bg")
    val pulse by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color(preset.primaryColorHex), Color(preset.secondaryColorHex)),
            ),
        )
        val alpha = if (preset.animated) pulse else 0.14f
        val lineColor = Color(preset.accentHex).copy(alpha = alpha)
        val step = (size.width / 8f).coerceAtLeast(32f)
        var x = 0f
        while (x <= size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
            y += step
        }
    }
}

@Composable
private fun PreviewBrandingImageOverlay(
    layer: OverlayImageLayer,
    playheadMs: Long,
    canvasW: Float,
    canvasH: Float,
) {
    if (!layer.enabled || !layer.visible || layer.assetUri.isNullOrBlank()) return
    val visibleNow = isWithinWindow(
        playheadMs,
        layer.startTimeMs,
        layer.endTimeMs,
        layer.applyThroughoutVideo || layer.persistentDisplay,
    )
    if (!visibleNow) return

    CenteredNormalizedImageOverlay(
        uriString = layer.assetUri.orEmpty(),
        contentDescription = layer.displayName,
        normalizedX = layer.normalizedX,
        normalizedY = layer.normalizedY,
        scale = layer.scale,
        opacity = layer.opacity,
        canvasW = canvasW,
        canvasH = canvasH,
    )
}

/**
 * Centers an overlay image's actual measured bounds on (normalizedX, normalizedY),
 * matching Media3's StaticOverlaySettings.setOverlayFrameAnchor(0f, 0f).
 */
@Composable
private fun CenteredNormalizedImageOverlay(
    uriString: String,
    contentDescription: String,
    normalizedX: Float,
    normalizedY: Float,
    scale: Float,
    opacity: Float,
    canvasW: Float,
    canvasH: Float,
) {
    val targetWidthPx = (canvasW * scale).coerceAtLeast(32f)
    val density = LocalDensity.current
    val widthDp = with(density) { targetWidthPx.toDp() }
    var measuredSize by remember { mutableStateOf(IntSize(targetWidthPx.roundToInt(), (targetWidthPx * 0.25f).roundToInt())) }

    val xPx = (canvasW * normalizedX - measuredSize.width / 2f).roundToInt()
    val yPx = (canvasH * normalizedY - measuredSize.height / 2f).roundToInt()

    AsyncImage(
        model = uriString,
        contentDescription = contentDescription,
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(widthDp)
            .onSizeChanged { measuredSize = it }
            .alpha(opacity.coerceIn(0f, 1f)),
        contentScale = ContentScale.FillWidth,
    )
}

@Composable
private fun ScrollingTickerBar(
    text: String,
    bgColor: Color,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ticker")
    val shift by transition.animateFloat(
        initialValue = 1f,
        targetValue = -1.2f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ticker_shift",
    )

    Row(
        modifier = modifier
            .background(bgColor)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .background(accentColor)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text("LIVE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .clipToBounds()
                .padding(horizontal = 6.dp),
        ) {
            val offsetPx = (constraints.maxWidth * shift).roundToInt()
            Text(
                text = text,
                color = textColor,
                fontSize = 10.sp,
                maxLines = 1,
                modifier = Modifier.offset { IntOffset(offsetPx, 0) },
            )
        }
    }
}

private fun isWithinWindow(
    playheadMs: Long,
    startMs: Long,
    endMs: Long,
    applyThroughout: Boolean,
): Boolean = applyThroughout || playheadMs in startMs..endMs
