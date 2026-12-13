package com.hmorix.editor.feature.editor

import com.hmorix.editor.core.model.BackgroundReplacementConfig
import com.hmorix.editor.core.model.BackgroundReplacementMode

/**
 * Modular integration point for presenter background removal / chroma-keying.
 * Future ML Kit Selfie Segmentation or OpenGL shader implementations plug in here
 * without modifying UI state models or timeline logic.
 */
interface BackgroundSegmenter {
    val providerName: String
    val supportsRealtimeMlSegmentation: Boolean
    fun describeStatus(config: BackgroundReplacementConfig): String
}

/** Default built-in implementation documenting chroma-key & ML plugin readiness. */
class DefaultBackgroundSegmenter : BackgroundSegmenter {
    override val providerName: String = "HMORIX Chroma & Studio Hook"
    override val supportsRealtimeMlSegmentation: Boolean = false

    override fun describeStatus(config: BackgroundReplacementConfig): String {
        return when (config.mode) {
            BackgroundReplacementMode.NONE -> "Original presenter background active."
            BackgroundReplacementMode.CHROMA_KEY_GREEN -> "Green-screen chroma parameters active (threshold ${(config.similarityThreshold * 100).toInt()}%)."
            BackgroundReplacementMode.CHROMA_KEY_BLUE -> "Blue-screen chroma parameters active (threshold ${(config.similarityThreshold * 100).toInt()}%)."
            BackgroundReplacementMode.AI_SEGMENTATION_HOOK ->
                "AI Segmentation hook selected. Plug an ML segmentation GlEffect provider into BackgroundSegmenter for matte-free background removal."
        }
    }
}
