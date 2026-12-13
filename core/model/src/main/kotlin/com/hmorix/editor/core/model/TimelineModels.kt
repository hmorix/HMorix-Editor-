package com.hmorix.editor.core.model

import kotlinx.serialization.Serializable

/** Timeline track categories including dedicated branding and audio tracks. */
@Serializable
enum class TrackType(val label: String) {
    BACKGROUND("Background"),
    MAIN_VIDEO("Video / Presenter"),
    MEDIA_OVERLAY("Overlays"),
    HEADER("Heading Image"),
    FOOTER("Footer Image"),
    BROADCAST_GRAPHICS("Headlines & Ticker"),
    VOICE_OVER("Voice-Over"),
    BACKGROUND_SOUND("Background Sound"),
    SFX("Sound Effects"),
}

/** Supported news video transitions between timeline clips. */
@Serializable
enum class TransitionType(val displayName: String) {
    CUT("Hard Cut"),
    CROSSFADE("Crossfade"),
    WIPE_LEFT("Broadcast Wipe Left"),
    NEWS_STINGER_FLASH("News Stinger Flash"),
    SLIDE_UP("Slide Up"),
}

/** Transition configuration attached to the outgoing boundary of a timeline clip. */
@Serializable
data class TransitionSpec(
    val type: TransitionType = TransitionType.CUT,
    val durationMs: Long = 450L,
)

/** Individual editable clip placed on a timeline track. */
@Serializable
data class TimelineClip(
    val id: String,
    val assetId: String? = null,
    val uriString: String? = null,
    val label: String,
    val trackType: TrackType,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val sourceTrimStartMs: Long = 0L,
    val sourceTrimEndMs: Long = 0L,
    val loopToFillDuration: Boolean = false,
    val applyThroughoutVideo: Boolean = false,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
    val transitionOut: TransitionSpec = TransitionSpec(),
) {
    val durationMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
}

/** A single horizontal track on the multi-track timeline. */
@Serializable
data class TimelineTrack(
    val id: String,
    val type: TrackType,
    val label: String,
    val muted: Boolean = false,
    val locked: Boolean = false,
    val clips: List<TimelineClip> = emptyList(),
)
