package com.hmorix.editor.core.model

import kotlinx.serialization.Serializable

/** Supported sources for the reusable News Background layer. */
@Serializable
enum class BackgroundSourceType {
    STUDIO_PRESET,
    IMAGE,
    VIDEO,
    ANIMATED_BACKGROUND,
}

/** Scaling behavior for background media within the project canvas. */
@Serializable
enum class BackgroundScaleMode {
    FILL_CROP,
    FIT_CONTAIN,
}

/** Independent configuration for the reusable News Background layer. */
@Serializable
data class BackgroundLayer(
    val enabled: Boolean = true,
    val sourceType: BackgroundSourceType = BackgroundSourceType.STUDIO_PRESET,
    val assetUri: String? = null,
    val presetId: String? = "studio_dark_grid",
    val displayName: String = "Studio Dark Grid",
    val loopEnabled: Boolean = true,
    val applyThroughoutVideo: Boolean = true,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 30_000L,
    val scaleMode: BackgroundScaleMode = BackgroundScaleMode.FILL_CROP,
)

/**
 * Independent configuration for an image overlay branding layer (Header or Footer).
 * Coordinates use normalized 0f..1f centers relative to the output frame.
 */
@Serializable
data class OverlayImageLayer(
    val enabled: Boolean = false,
    val visible: Boolean = true,
    val assetUri: String? = null,
    val displayName: String = "None selected",
    val scale: Float = 1.0f,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.08f,
    val opacity: Float = 1.0f,
    val persistentDisplay: Boolean = true,
    val applyThroughoutVideo: Boolean = true,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 30_000L,
)

/** Independent configuration for the looping background audio track. */
@Serializable
data class LoopingAudioLayer(
    val enabled: Boolean = false,
    val assetUri: String? = null,
    val presetId: String? = "audio_news_pulse",
    val displayName: String = "News Studio Pulse",
    val volume: Float = 0.35f,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 15_000L,
    val fadeInMs: Long = 400L,
    val fadeOutMs: Long = 600L,
    val loopEnabled: Boolean = true,
    val applyThroughoutVideo: Boolean = true,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 30_000L,
)

/**
 * Reusable News Branding & Broadcast Layout System configuration.
 * All four elements remain strictly independent.
 */
@Serializable
data class NewsBrandingConfig(
    val activePresetId: String? = null,
    val activePresetName: String? = null,
    val background: BackgroundLayer = BackgroundLayer(),
    val header: OverlayImageLayer = OverlayImageLayer(
        normalizedX = 0.5f,
        normalizedY = 0.08f,
    ),
    val footer: OverlayImageLayer = OverlayImageLayer(
        normalizedX = 0.5f,
        normalizedY = 0.92f,
    ),
    val backgroundAudio: LoopingAudioLayer = LoopingAudioLayer(),
)

/** Saved reusable preset bundling all four news branding elements together. */
@Serializable
data class NewsBrandingPreset(
    val id: String,
    val name: String,
    val description: String = "",
    val isBuiltIn: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val config: NewsBrandingConfig,
)
