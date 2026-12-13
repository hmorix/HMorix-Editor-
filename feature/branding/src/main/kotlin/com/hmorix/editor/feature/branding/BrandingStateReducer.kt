package com.hmorix.editor.feature.branding

import com.hmorix.editor.core.model.BackgroundLayer
import com.hmorix.editor.core.model.LoopingAudioLayer
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.OverlayImageLayer

/**
 * Pure state transitions for the Reusable News Branding & Broadcast Layout System.
 * Each updater mutates strictly one independent layer while leaving the other three untouched.
 */
object BrandingStateReducer {

    fun updateBackground(
        config: NewsBrandingConfig,
        transform: (BackgroundLayer) -> BackgroundLayer,
    ): NewsBrandingConfig = config.copy(background = transform(config.background))

    fun updateHeader(
        config: NewsBrandingConfig,
        transform: (OverlayImageLayer) -> OverlayImageLayer,
    ): NewsBrandingConfig = config.copy(header = transform(config.header))

    fun updateFooter(
        config: NewsBrandingConfig,
        transform: (OverlayImageLayer) -> OverlayImageLayer,
    ): NewsBrandingConfig = config.copy(footer = transform(config.footer))

    fun updateBackgroundAudio(
        config: NewsBrandingConfig,
        transform: (LoopingAudioLayer) -> LoopingAudioLayer,
    ): NewsBrandingConfig = config.copy(backgroundAudio = transform(config.backgroundAudio))

    fun applyPreset(
        preset: NewsBrandingPreset,
        projectDurationMs: Long,
    ): NewsBrandingConfig {
        val cfg = preset.config
        return cfg.copy(
            activePresetId = preset.id,
            activePresetName = preset.name,
            background = if (cfg.background.applyThroughoutVideo) {
                cfg.background.copy(startTimeMs = 0L, endTimeMs = projectDurationMs)
            } else cfg.background,
            header = if (cfg.header.applyThroughoutVideo) {
                cfg.header.copy(startTimeMs = 0L, endTimeMs = projectDurationMs)
            } else cfg.header,
            footer = if (cfg.footer.applyThroughoutVideo || cfg.footer.persistentDisplay) {
                cfg.footer.copy(startTimeMs = 0L, endTimeMs = projectDurationMs)
            } else cfg.footer,
            backgroundAudio = if (cfg.backgroundAudio.applyThroughoutVideo) {
                cfg.backgroundAudio.copy(startTimeMs = 0L, endTimeMs = projectDurationMs)
            } else cfg.backgroundAudio,
        )
    }
}
