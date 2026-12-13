package com.hmorix.editor.core.model

import kotlinx.serialization.Serializable

/** Supported output aspect ratios for news reels, shorts, and broadcast videos. */
@Serializable
enum class AspectRatio(
    val label: String,
    val width: Int,
    val height: Int,
) {
    REELS_9_16("Instagram Reels (9:16)", 1080, 1920),
    SHORTS_9_16("YouTube Shorts (9:16)", 1080, 1920),
    LANDSCAPE_16_9("Broadcast (16:9)", 1920, 1080),
}

/** Pre-configured broadcast starter templates for beginners. */
@Serializable
enum class NewsTemplate(
    val displayName: String,
    val description: String,
    val defaultHeadline: String,
    val defaultTickerText: String,
    val accentHex: Long,
) {
    BREAKING_NEWS(
        displayName = "Breaking News",
        description = "High-contrast red banner, urgent ticker, and presenter framing.",
        defaultHeadline = "BREAKING NEWS: LIVE REPORT",
        defaultTickerText = "BREAKING UPDATE • STAY WITH HMORIX NEWS FOR LIVE COVERAGE • VERIFIED GROUND REPORT",
        accentHex = 0xFFD91E2A,
    ),
    STUDIO_BULLETIN(
        displayName = "Studio Bulletin",
        description = "Clean studio backdrop with header, footer, and lower-third graphics.",
        defaultHeadline = "DAILY NEWS BULLETIN",
        defaultTickerText = "TOP STORIES TODAY • REGIONAL & NATIONAL UPDATES • WATCH FULL COVERAGE",
        accentHex = 0xFF1565C0,
    ),
    FIELD_REPORT(
        displayName = "Field Report",
        description = "Mobile reporter layout with location lower third and voice-over focus.",
        defaultHeadline = "GROUND REPORT",
        defaultTickerText = "ON THE GROUND • EXCLUSIVE INTERVIEWS & LIVE VISUALS",
        accentHex = 0xFF00897B,
    ),
    REELS_QUICK_NEWS(
        displayName = "Reels Quick News",
        description = "Vertical 9:16 fast-paced briefing with bold subtitles and ticker.",
        defaultHeadline = "60-SECOND NEWS BRIEF",
        defaultTickerText = "QUICK UPDATE • FOLLOW FOR DAILY VERIFIED NEWS REELS",
        accentHex = 0xFFE65100,
    ),
}

/** Classification of imported or built-in media assets. */
@Serializable
enum class MediaType {
    VIDEO,
    IMAGE,
    AUDIO,
    ANIMATED_BACKGROUND,
}

/** Metadata record for any user-imported or built-in studio media item. */
@Serializable
data class MediaAsset(
    val id: String,
    val displayName: String,
    val uriString: String,
    val type: MediaType,
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val isBuiltIn: Boolean = false,
)

/** Root editable news video project document. */
@Serializable
data class NewsProject(
    val id: String,
    val title: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val aspectRatio: AspectRatio = AspectRatio.REELS_9_16,
    val template: NewsTemplate = NewsTemplate.BREAKING_NEWS,
    val totalDurationMs: Long = 30_000L,
    val importedAssets: List<MediaAsset> = emptyList(),
    val tracks: List<TimelineTrack> = emptyList(),
    val brandingConfig: NewsBrandingConfig = NewsBrandingConfig(),
    val overlays: BroadcastOverlays = BroadcastOverlays(),
    val presenterConfig: PresenterConfig = PresenterConfig(),
    val backgroundReplacement: BackgroundReplacementConfig = BackgroundReplacementConfig(),
    val mainVideoVolume: Float = 1.0f,
    val voiceOverVolume: Float = 1.0f,
    val exportConfig: ExportConfig = ExportConfig(),
)
