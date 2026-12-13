package com.hmorix.editor.core.model

import kotlinx.serialization.Serializable

/** Channel logo overlay settings. */
@Serializable
data class ChannelLogoConfig(
    val enabled: Boolean = false,
    val assetUri: String? = null,
    val normalizedX: Float = 0.86f,
    val normalizedY: Float = 0.14f,
    val scale: Float = 0.16f,
    val opacity: Float = 0.95f,
)

/** Top or mid-frame headline banner settings. */
@Serializable
data class HeadlineOverlay(
    val enabled: Boolean = true,
    val text: String = "BREAKING NEWS",
    val backgroundHex: Long = 0xFFD91E2A,
    val textHex: Long = 0xFFFFFFFF,
    val normalizedY: Float = 0.18f,
    val fontScale: Float = 1.0f,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 30_000L,
    val applyThroughoutVideo: Boolean = true,
)

/** Reporter / speaker identification lower third. */
@Serializable
data class LowerThirdOverlay(
    val enabled: Boolean = true,
    val title: String = "HMORIX CORRESPONDENT",
    val subtitle: String = "LIVE STUDIO DESK",
    val accentHex: Long = 0xFF1565C0,
    val startTimeMs: Long = 1_000L,
    val endTimeMs: Long = 12_000L,
)

/** Scrolling news ticker ribbon at the lower edge of the frame. */
@Serializable
data class NewsTickerConfig(
    val enabled: Boolean = true,
    val text: String = "BREAKING NEWS • HMORIX EDITOR LIVE BROADCAST TEMPLATE • SUBSCRIBE FOR UPDATES",
    val speedPxPerSec: Float = 140f,
    val backgroundHex: Long = 0xFF0D1B2A,
    val textHex: Long = 0xFFFFFFFF,
    val accentHex: Long = 0xFFD91E2A,
    val normalizedY: Float = 0.84f,
)

/** Timed subtitle / teleprompter script cue. */
@Serializable
data class ScriptCue(
    val id: String,
    val text: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
)

/** Image or video picture-in-picture overlay item. */
@Serializable
data class MediaOverlayItem(
    val id: String,
    val assetId: String,
    val uriString: String,
    val displayName: String,
    val isVideo: Boolean,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.45f,
    val scale: Float = 0.45f,
    val opacity: Float = 1.0f,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 8_000L,
)

/** Aggregated broadcast graphics & script state for a project. */
@Serializable
data class BroadcastOverlays(
    val channelLogo: ChannelLogoConfig = ChannelLogoConfig(),
    val headline: HeadlineOverlay = HeadlineOverlay(),
    val lowerThird: LowerThirdOverlay = LowerThirdOverlay(),
    val ticker: NewsTickerConfig = NewsTickerConfig(),
    val scriptRawText: String = "",
    val subtitlesEnabled: Boolean = true,
    val scriptCues: List<ScriptCue> = emptyList(),
    val mediaOverlays: List<MediaOverlayItem> = emptyList(),
)
