package com.hmorix.editor.core.data

import com.hmorix.editor.core.model.BackgroundLayer
import com.hmorix.editor.core.model.BackgroundSourceType
import com.hmorix.editor.core.model.LoopingAudioLayer
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.OverlayImageLayer

/** Descriptor for built-in news studio backgrounds available offline. */
data class StudioBackgroundPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentHex: Long,
    val animated: Boolean,
)

/** Descriptor for built-in news background music / sound presets. */
data class StudioAudioPreset(
    val id: String,
    val name: String,
    val description: String,
    val defaultDurationMs: Long,
    val tempoBpm: Int,
)

/** Catalog of built-in studio backgrounds, audio beds, and starter branding presets. */
object BuiltInStudioCatalog {

    val studioBackgrounds: List<StudioBackgroundPreset> = listOf(
        StudioBackgroundPreset(
            id = "studio_dark_grid",
            name = "Studio Dark Grid",
            subtitle = "Deep navy newsroom horizon with subtle animated grid",
            primaryColorHex = 0xFF0A1220,
            secondaryColorHex = 0xFF14243D,
            accentHex = 0xFFE52534,
            animated = true,
        ),
        StudioBackgroundPreset(
            id = "breaking_red_pulse",
            name = "Breaking Red Pulse",
            subtitle = "High-urgency crimson studio backdrop",
            primaryColorHex = 0xFF1A070B,
            secondaryColorHex = 0xFF3E0C15,
            accentHex = 0xFFFF3D47,
            animated = true,
        ),
        StudioBackgroundPreset(
            id = "global_desk_blue",
            name = "Global Desk Blue",
            subtitle = "Clean broadcast cyan-blue studio wall",
            primaryColorHex = 0xFF081B2E,
            secondaryColorHex = 0xFF0F3557,
            accentHex = 0xFF29B6F6,
            animated = false,
        ),
        StudioBackgroundPreset(
            id = "editorial_slate",
            name = "Editorial Slate",
            subtitle = "Minimal neutral studio dark slate for explainers",
            primaryColorHex = 0xFF12151C,
            secondaryColorHex = 0xFF1F2530,
            accentHex = 0xFF00BFA5,
            animated = false,
        ),
    )

    val studioAudioBeds: List<StudioAudioPreset> = listOf(
        StudioAudioPreset(
            id = "audio_news_pulse",
            name = "News Studio Pulse",
            description = "Steady broadcast tension bed (loop-ready)",
            defaultDurationMs = 12_000L,
            tempoBpm = 116,
        ),
        StudioAudioPreset(
            id = "audio_breaking_alert",
            name = "Breaking Headline Bed",
            description = "Energetic rhythmic newsroom synth bed",
            defaultDurationMs = 10_000L,
            tempoBpm = 128,
        ),
        StudioAudioPreset(
            id = "audio_soft_bulletin",
            name = "Soft Evening Bulletin",
            description = "Calm ambient underscore for voice-over reports",
            defaultDurationMs = 16_000L,
            tempoBpm = 92,
        ),
    )

    val builtInPresets: List<NewsBrandingPreset> = listOf(
        NewsBrandingPreset(
            id = "preset_hmorix_news_standard",
            name = "HMORIX NEWS STANDARD",
            description = "Studio Dark Grid background, header/footer layout slots, and looping News Studio Pulse audio.",
            isBuiltIn = true,
            config = NewsBrandingConfig(
                activePresetId = "preset_hmorix_news_standard",
                activePresetName = "HMORIX NEWS STANDARD",
                background = BackgroundLayer(
                    enabled = true,
                    sourceType = BackgroundSourceType.STUDIO_PRESET,
                    presetId = "studio_dark_grid",
                    displayName = "Studio Dark Grid",
                    loopEnabled = true,
                    applyThroughoutVideo = true,
                ),
                header = OverlayImageLayer(
                    enabled = true,
                    visible = true,
                    displayName = "Channel Header Slot",
                    normalizedX = 0.5f,
                    normalizedY = 0.08f,
                    scale = 0.92f,
                    opacity = 1.0f,
                    persistentDisplay = true,
                    applyThroughoutVideo = true,
                ),
                footer = OverlayImageLayer(
                    enabled = true,
                    visible = true,
                    displayName = "Channel Footer Slot",
                    normalizedX = 0.5f,
                    normalizedY = 0.92f,
                    scale = 0.94f,
                    opacity = 1.0f,
                    persistentDisplay = true,
                    applyThroughoutVideo = true,
                ),
                backgroundAudio = LoopingAudioLayer(
                    enabled = true,
                    presetId = "audio_news_pulse",
                    displayName = "News Studio Pulse",
                    volume = 0.30f,
                    trimStartMs = 0L,
                    trimEndMs = 12_000L,
                    fadeInMs = 350L,
                    fadeOutMs = 500L,
                    loopEnabled = true,
                    applyThroughoutVideo = true,
                ),
            ),
        ),
        NewsBrandingPreset(
            id = "preset_breaking_live",
            name = "BREAKING LIVE PACK",
            description = "Breaking Red Pulse backdrop with energetic looping background bed.",
            isBuiltIn = true,
            config = NewsBrandingConfig(
                activePresetId = "preset_breaking_live",
                activePresetName = "BREAKING LIVE PACK",
                background = BackgroundLayer(
                    enabled = true,
                    sourceType = BackgroundSourceType.ANIMATED_BACKGROUND,
                    presetId = "breaking_red_pulse",
                    displayName = "Breaking Red Pulse",
                    loopEnabled = true,
                    applyThroughoutVideo = true,
                ),
                header = OverlayImageLayer(
                    enabled = true,
                    visible = true,
                    displayName = "Breaking Header Slot",
                    normalizedX = 0.5f,
                    normalizedY = 0.07f,
                    scale = 0.95f,
                    persistentDisplay = true,
                    applyThroughoutVideo = true,
                ),
                footer = OverlayImageLayer(
                    enabled = true,
                    visible = true,
                    displayName = "Breaking Footer Slot",
                    normalizedX = 0.5f,
                    normalizedY = 0.93f,
                    scale = 0.95f,
                    persistentDisplay = true,
                    applyThroughoutVideo = true,
                ),
                backgroundAudio = LoopingAudioLayer(
                    enabled = true,
                    presetId = "audio_breaking_alert",
                    displayName = "Breaking Headline Bed",
                    volume = 0.35f,
                    trimStartMs = 0L,
                    trimEndMs = 10_000L,
                    fadeInMs = 250L,
                    fadeOutMs = 450L,
                    loopEnabled = true,
                    applyThroughoutVideo = true,
                ),
            ),
        ),
    )

    fun findBackground(presetId: String?): StudioBackgroundPreset =
        studioBackgrounds.firstOrNull { it.id == presetId } ?: studioBackgrounds.first()

    fun findAudio(presetId: String?): StudioAudioPreset =
        studioAudioBeds.firstOrNull { it.id == presetId } ?: studioAudioBeds.first()
}
