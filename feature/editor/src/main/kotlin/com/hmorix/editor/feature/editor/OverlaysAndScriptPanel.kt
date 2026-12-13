package com.hmorix.editor.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.LabeledSliderRow
import com.hmorix.editor.core.designsystem.LabeledToggleRow
import com.hmorix.editor.core.model.BackgroundReplacementConfig
import com.hmorix.editor.core.model.BackgroundReplacementMode
import com.hmorix.editor.core.model.BroadcastOverlays
import com.hmorix.editor.core.model.MediaType
import com.hmorix.editor.core.model.PresenterConfig
import com.hmorix.editor.core.model.PresenterLayoutMode
import com.hmorix.editor.core.model.ScriptCue
import com.hmorix.editor.feature.media.MediaImporter
import kotlinx.coroutines.launch
import java.util.UUID

/** Broadcast graphics controls: Channel Logo, Headlines, Lower Thirds, Ticker, Script & Subtitles. */
@Composable
fun OverlaysAndScriptPanel(
    overlays: BroadcastOverlays,
    projectDurationMs: Long,
    onOverlaysChange: (BroadcastOverlays) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = MediaImporter.inspectPickedUri(context, uri, MediaType.IMAGE)
                onOverlaysChange(
                    overlays.copy(
                        channelLogo = overlays.channelLogo.copy(enabled = true, assetUri = asset.uriString),
                    ),
                )
            }
        }
    }

    LazyColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EditorSectionCard(title = "Channel Logo") {
                LabeledToggleRow(
                    label = "Show Channel Logo",
                    checked = overlays.channelLogo.enabled,
                    onCheckedChange = { onOverlaysChange(overlays.copy(channelLogo = overlays.channelLogo.copy(enabled = it))) },
                )
                Button(
                    onClick = { logoPicker.launch(arrayOf("image/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastBlue),
                ) { Text("Upload Channel Logo PNG") }
                LabeledSliderRow(
                    label = "Logo Size",
                    value = overlays.channelLogo.scale,
                    valueRange = 0.08f..0.4f,
                    valueLabel = "${(overlays.channelLogo.scale * 100).toInt()}%",
                    onValueChange = { onOverlaysChange(overlays.copy(channelLogo = overlays.channelLogo.copy(scale = it))) },
                )
                LabeledSliderRow(
                    label = "Logo Opacity",
                    value = overlays.channelLogo.opacity,
                    valueRange = 0.1f..1f,
                    valueLabel = "${(overlays.channelLogo.opacity * 100).toInt()}%",
                    onValueChange = { onOverlaysChange(overlays.copy(channelLogo = overlays.channelLogo.copy(opacity = it))) },
                )
            }
        }

        item {
            EditorSectionCard(title = "Headline Banner") {
                LabeledToggleRow(
                    label = "Enable Headline",
                    checked = overlays.headline.enabled,
                    onCheckedChange = { onOverlaysChange(overlays.copy(headline = overlays.headline.copy(enabled = it))) },
                )
                OutlinedTextField(
                    value = overlays.headline.text,
                    onValueChange = { onOverlaysChange(overlays.copy(headline = overlays.headline.copy(text = it))) },
                    label = { Text("Headline Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            EditorSectionCard(title = "Lower Third") {
                LabeledToggleRow(
                    label = "Enable Lower Third",
                    checked = overlays.lowerThird.enabled,
                    onCheckedChange = { onOverlaysChange(overlays.copy(lowerThird = overlays.lowerThird.copy(enabled = it))) },
                )
                OutlinedTextField(
                    value = overlays.lowerThird.title,
                    onValueChange = { onOverlaysChange(overlays.copy(lowerThird = overlays.lowerThird.copy(title = it))) },
                    label = { Text("Reporter / Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = overlays.lowerThird.subtitle,
                    onValueChange = { onOverlaysChange(overlays.copy(lowerThird = overlays.lowerThird.copy(subtitle = it))) },
                    label = { Text("Location / Role") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            EditorSectionCard(title = "Scrolling News Ticker") {
                LabeledToggleRow(
                    label = "Enable News Ticker",
                    checked = overlays.ticker.enabled,
                    onCheckedChange = { onOverlaysChange(overlays.copy(ticker = overlays.ticker.copy(enabled = it))) },
                )
                OutlinedTextField(
                    value = overlays.ticker.text,
                    onValueChange = { onOverlaysChange(overlays.copy(ticker = overlays.ticker.copy(text = it))) },
                    label = { Text("Ticker Headlines") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            EditorSectionCard(title = "Script & Subtitles") {
                LabeledToggleRow(
                    label = "Display Subtitles",
                    checked = overlays.subtitlesEnabled,
                    onCheckedChange = { onOverlaysChange(overlays.copy(subtitlesEnabled = it)) },
                )
                OutlinedTextField(
                    value = overlays.scriptRawText,
                    onValueChange = { onOverlaysChange(overlays.copy(scriptRawText = it)) },
                    label = { Text("News Script (1 sentence per line)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val lines = overlays.scriptRawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            if (lines.isNotEmpty()) {
                                val step = (projectDurationMs / lines.size).coerceAtLeast(1_500L)
                                val cues = lines.mapIndexed { idx, line ->
                                    ScriptCue(
                                        id = UUID.randomUUID().toString(),
                                        text = line,
                                        startTimeMs = idx * step,
                                        endTimeMs = (idx + 1) * step,
                                    )
                                }
                                onOverlaysChange(overlays.copy(scriptCues = cues, subtitlesEnabled = true))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                    ) {
                        Text("Auto-Time Subtitles (${overlays.scriptCues.size} cues)")
                    }
                }
            }
        }
    }
}

/** Presenter framing & modular Background Replacement settings panel. */
@Composable
fun PresenterAndBgPanel(
    presenter: PresenterConfig,
    bgReplacement: BackgroundReplacementConfig,
    onPresenterChange: (PresenterConfig) -> Unit,
    onBgReplacementChange: (BackgroundReplacementConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val segmenter = remember { DefaultBackgroundSegmenter() }

    LazyColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EditorSectionCard(title = "Presenter Mode") {
                LabeledToggleRow(
                    label = "Show Presenter Video Layer",
                    checked = presenter.enabled,
                    onCheckedChange = { onPresenterChange(presenter.copy(enabled = it)) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PresenterLayoutMode.entries) { mode ->
                        FilterChip(
                            selected = presenter.layoutMode == mode,
                            onClick = { onPresenterChange(presenter.copy(layoutMode = mode)) },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }

        item {
            EditorSectionCard(title = "Background Replacement") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BackgroundReplacementMode.entries) { mode ->
                        FilterChip(
                            selected = bgReplacement.mode == mode,
                            onClick = { onBgReplacementChange(bgReplacement.copy(mode = mode)) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text(
                    text = segmenter.describeStatus(bgReplacement),
                    style = MaterialTheme.typography.labelMedium,
                    color = HmorixColors.BroadcastTeal,
                )
                if (bgReplacement.mode == BackgroundReplacementMode.CHROMA_KEY_GREEN ||
                    bgReplacement.mode == BackgroundReplacementMode.CHROMA_KEY_BLUE
                ) {
                    LabeledSliderRow(
                        label = "Key Similarity Threshold",
                        value = bgReplacement.similarityThreshold,
                        valueRange = 0.05f..0.85f,
                        valueLabel = "${(bgReplacement.similarityThreshold * 100).toInt()}%",
                        onValueChange = { onBgReplacementChange(bgReplacement.copy(similarityThreshold = it)) },
                    )
                    LabeledSliderRow(
                        label = "Edge Smoothness",
                        value = bgReplacement.smoothness,
                        valueRange = 0.0f..0.5f,
                        valueLabel = "${(bgReplacement.smoothness * 100).toInt()}%",
                        onValueChange = { onBgReplacementChange(bgReplacement.copy(smoothness = it)) },
                    )
                }
            }
        }
    }
}
