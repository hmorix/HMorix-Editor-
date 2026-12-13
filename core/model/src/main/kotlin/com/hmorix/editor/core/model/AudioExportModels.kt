package com.hmorix.editor.core.model

import kotlinx.serialization.Serializable

/** Framing presets for the presenter video layer. */
@Serializable
enum class PresenterLayoutMode(val label: String) {
    FULL_SCREEN("Full Screen"),
    PIP_BOTTOM_RIGHT("PiP Bottom Right"),
    PIP_BOTTOM_LEFT("PiP Bottom Left"),
    STUDIO_SPLIT("Studio Split"),
}

/** Presenter video positioning & framing settings. */
@Serializable
data class PresenterConfig(
    val enabled: Boolean = true,
    val layoutMode: PresenterLayoutMode = PresenterLayoutMode.FULL_SCREEN,
    val scale: Float = 1.0f,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.5f,
    val borderEnabled: Boolean = false,
)

/** Background replacement mode for presenter footage. */
@Serializable
enum class BackgroundReplacementMode(val label: String) {
    NONE("Original Background"),
    CHROMA_KEY_GREEN("Green Screen Key"),
    CHROMA_KEY_BLUE("Blue Screen Key"),
    AI_SEGMENTATION_HOOK("AI Segmentation (Plugin)"),
}

/** Configuration passed to the preview/export BackgroundSegmenter integration point. */
@Serializable
data class BackgroundReplacementConfig(
    val mode: BackgroundReplacementMode = BackgroundReplacementMode.NONE,
    val similarityThreshold: Float = 0.35f,
    val smoothness: Float = 0.12f,
)

/** Output video encoding parameters. */
@Serializable
enum class ExportResolution(val label: String, val shortEdge: Int) {
    HD_720P("720p HD", 720),
    FHD_1080P("1080p Full HD", 1080),
}

@Serializable
data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 30,
    val videoBitrateMbps: Int = 10,
    val audioBitrateKbps: Int = 192,
    val outputFileName: String = "hmorix_news_export",
)

/** Live state emitted during Media3 Transformer export. */
sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val progressPercent: Int, val stageLabel: String) : ExportState
    data class Completed(val outputUri: String, val outputPath: String) : ExportState
    data class Failed(val message: String) : ExportState
    data object Cancelled : ExportState
}
