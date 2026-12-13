package com.hmorix.editor.feature.branding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hmorix.editor.core.data.BuiltInStudioCatalog
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.LabeledSliderRow
import com.hmorix.editor.core.designsystem.LabeledToggleRow
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.BackgroundLayer
import com.hmorix.editor.core.model.BackgroundScaleMode
import com.hmorix.editor.core.model.BackgroundSourceType
import com.hmorix.editor.core.model.LoopingAudioLayer
import com.hmorix.editor.core.model.MediaType
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.OverlayImageLayer
import com.hmorix.editor.feature.media.MediaImporter
import kotlinx.coroutines.launch

private val BrandingTabs = listOf("Presets", "Background", "Header", "Footer", "BG Sound")

/**
 * Full Reusable News Branding & Broadcast Layout panel.
 * Houses independent sections for Background, Header PNG, Footer PNG,
 * Looping Background Sound, and one-tap News Branding Presets.
 */
@Composable
fun BrandingPanel(
    config: NewsBrandingConfig,
    projectDurationMs: Long,
    presets: List<NewsBrandingPreset>,
    onConfigChange: (NewsBrandingConfig) -> Unit,
    onApplyPreset: (NewsBrandingPreset) -> Unit,
    onSavePreset: (name: String, description: String) -> Unit,
    onDeletePreset: (presetId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = HmorixColors.Surface,
            contentColor = HmorixColors.TextPrimary,
            edgePadding = 8.dp,
        ) {
            BrandingTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, style = MaterialTheme.typography.titleSmall) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                0 -> item {
                    PresetsSection(
                        activePresetName = config.activePresetName,
                        config = config,
                        presets = presets,
                        onApplyPreset = onApplyPreset,
                        onOpenSaveDialog = { showSavePresetDialog = true },
                        onDeletePreset = onDeletePreset,
                    )
                }
                1 -> item {
                    BackgroundLayerEditor(
                        layer = config.background,
                        projectDurationMs = projectDurationMs,
                        onChange = { updated ->
                            onConfigChange(BrandingStateReducer.updateBackground(config) { updated })
                        },
                    )
                }
                2 -> item {
                    ImageOverlayLayerEditor(
                        title = "Heading Image / Header",
                        layer = config.header,
                        projectDurationMs = projectDurationMs,
                        showPersistentToggle = false,
                        onChange = { updated ->
                            onConfigChange(BrandingStateReducer.updateHeader(config) { updated })
                        },
                        onSavePresetClick = { showSavePresetDialog = true },
                    )
                }
                3 -> item {
                    ImageOverlayLayerEditor(
                        title = "Footer Image",
                        layer = config.footer,
                        projectDurationMs = projectDurationMs,
                        showPersistentToggle = true,
                        onChange = { updated ->
                            onConfigChange(BrandingStateReducer.updateFooter(config) { updated })
                        },
                        onSavePresetClick = { showSavePresetDialog = true },
                    )
                }
                4 -> item {
                    LoopingAudioLayerEditor(
                        layer = config.backgroundAudio,
                        projectDurationMs = projectDurationMs,
                        onChange = { updated ->
                            onConfigChange(BrandingStateReducer.updateBackgroundAudio(config) { updated })
                        },
                    )
                }
            }
        }
    }

    if (showSavePresetDialog) {
        SaveBrandingPresetDialog(
            onDismiss = { showSavePresetDialog = false },
            onSave = { name, desc ->
                showSavePresetDialog = false
                onSavePreset(name, desc)
            },
        )
    }
}

@Composable
private fun PresetsSection(
    activePresetName: String?,
    config: NewsBrandingConfig,
    presets: List<NewsBrandingPreset>,
    onApplyPreset: (NewsBrandingPreset) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onDeletePreset: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorSectionCard(
            title = "News Branding Presets",
            trailing = {
                Button(
                    onClick = onOpenSaveDialog,
                    colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Save Preset", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            },
        ) {
            Text(
                text = "Active: ${activePresetName ?: "Custom Layout"} • Change any single tab above to swap one asset without altering the rest.",
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = "BG: ${if (config.background.enabled) config.background.displayName else "Off"} | " +
                    "Header: ${if (config.header.enabled) config.header.displayName else "Off"} | " +
                    "Footer: ${if (config.footer.enabled) config.footer.displayName else "Off"} | " +
                    "Audio: ${if (config.backgroundAudio.enabled) config.backgroundAudio.displayName else "Off"}",
                style = MaterialTheme.typography.labelMedium,
                color = HmorixColors.BroadcastTeal,
            )
        }

        presets.forEach { preset ->
            val isActive = preset.id == config.activePresetId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onApplyPreset(preset) },
                colors = CardDefaults.cardColors(containerColor = HmorixColors.SurfaceElevated),
                border = BorderStroke(1.dp, if (isActive) HmorixColors.BroadcastRed else HmorixColors.Border),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(preset.name, style = MaterialTheme.typography.titleMedium)
                        if (preset.description.isNotEmpty()) {
                            Text(preset.description, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            text = if (isActive) "Applied" else "Tap to apply all 4 branding layers",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) HmorixColors.BroadcastRed else HmorixColors.TextMuted,
                        )
                    }
                    if (!preset.isBuiltIn) {
                        IconButton(onClick = { onDeletePreset(preset.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Preset", tint = HmorixColors.BroadcastRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundLayerEditor(
    layer: BackgroundLayer,
    projectDurationMs: Long,
    onChange: (BackgroundLayer) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = MediaImporter.inspectPickedUri(context, uri, MediaType.IMAGE)
                onChange(
                    layer.copy(
                        enabled = true,
                        sourceType = BackgroundSourceType.IMAGE,
                        assetUri = asset.uriString,
                        presetId = null,
                        displayName = asset.displayName,
                    ),
                )
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = MediaImporter.inspectPickedUri(context, uri, MediaType.VIDEO)
                onChange(
                    layer.copy(
                        enabled = true,
                        sourceType = BackgroundSourceType.VIDEO,
                        assetUri = asset.uriString,
                        presetId = null,
                        displayName = asset.displayName,
                    ),
                )
            }
        }
    }

    EditorSectionCard(title = "News Background (${layer.displayName})") {
        LabeledToggleRow(
            label = "Enable News Background",
            checked = layer.enabled,
            onCheckedChange = { onChange(layer.copy(enabled = it)) },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { imagePicker.launch(arrayOf("image/*")) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.SurfaceHighlight),
            ) { Text("Upload Image", style = MaterialTheme.typography.labelMedium) }

            Button(
                onClick = { videoPicker.launch(arrayOf("video/*")) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.SurfaceHighlight),
            ) { Text("Upload Video", style = MaterialTheme.typography.labelMedium) }
        }

        Text("Default Studio & Animated Backgrounds", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BuiltInStudioCatalog.studioBackgrounds, key = { it.id }) { preset ->
                val selected = layer.presetId == preset.id && layer.assetUri == null
                Card(
                    modifier = Modifier.clickable {
                        onChange(
                            layer.copy(
                                enabled = true,
                                sourceType = if (preset.animated) BackgroundSourceType.ANIMATED_BACKGROUND else BackgroundSourceType.STUDIO_PRESET,
                                presetId = preset.id,
                                assetUri = null,
                                displayName = preset.name,
                            ),
                        )
                    },
                    border = BorderStroke(1.dp, if (selected) HmorixColors.BroadcastRed else HmorixColors.Border),
                    colors = CardDefaults.cardColors(containerColor = HmorixColors.Surface),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.primaryColorHex), Color(preset.secondaryColorHex)),
                                    ),
                                ),
                        )
                        Text(preset.name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        LabeledToggleRow(
            label = "Continuous Seamless Loop",
            subtitle = "Automatically restarts background video without interruption",
            checked = layer.loopEnabled,
            onCheckedChange = { onChange(layer.copy(loopEnabled = it)) },
        )

        LabeledToggleRow(
            label = "Apply Throughout Video",
            subtitle = "Spans full project duration (${formatDurationMs(projectDurationMs)})",
            checked = layer.applyThroughoutVideo,
            onCheckedChange = { applyAll ->
                onChange(
                    layer.copy(
                        applyThroughoutVideo = applyAll,
                        startTimeMs = if (applyAll) 0L else layer.startTimeMs,
                        endTimeMs = if (applyAll) projectDurationMs else layer.endTimeMs,
                    ),
                )
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackgroundScaleMode.entries.forEach { mode ->
                FilterChip(
                    selected = layer.scaleMode == mode,
                    onClick = { onChange(layer.copy(scaleMode = mode)) },
                    label = { Text(if (mode == BackgroundScaleMode.FILL_CROP) "Fill Canvas" else "Fit Inside") },
                )
            }
        }

        if (!layer.applyThroughoutVideo) {
            TimingSliders(
                startTimeMs = layer.startTimeMs,
                endTimeMs = layer.endTimeMs,
                projectDurationMs = projectDurationMs,
                onStartChange = { onChange(layer.copy(startTimeMs = it.coerceAtMost(layer.endTimeMs - 200L))) },
                onEndChange = { onChange(layer.copy(endTimeMs = it.coerceAtLeast(layer.startTimeMs + 200L))) },
            )
        }
    }
}

/**
 * Shared parameterized editor for Heading Image (Header) and Footer Image layers.
 * Avoids duplicating resize, X/Y position, opacity, visibility, and timing controls.
 */
@Composable
private fun ImageOverlayLayerEditor(
    title: String,
    layer: OverlayImageLayer,
    projectDurationMs: Long,
    showPersistentToggle: Boolean,
    onChange: (OverlayImageLayer) -> Unit,
    onSavePresetClick: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pngPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = MediaImporter.inspectPickedUri(context, uri, MediaType.IMAGE)
                onChange(
                    layer.copy(
                        enabled = true,
                        visible = true,
                        assetUri = asset.uriString,
                        displayName = asset.displayName,
                    ),
                )
            }
        }
    }

    EditorSectionCard(
        title = title,
        trailing = {
            TextButton(onClick = onSavePresetClick) {
                Text("Save Preset", color = HmorixColors.BroadcastTeal)
            }
        },
    ) {
        LabeledToggleRow(
            label = "Enable $title",
            checked = layer.enabled,
            onCheckedChange = { onChange(layer.copy(enabled = it)) },
        )
        LabeledToggleRow(
            label = "Visible in Preview & Export",
            checked = layer.visible,
            onCheckedChange = { onChange(layer.copy(visible = it)) },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Asset: ${layer.displayName}",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { pngPicker.launch(arrayOf("image/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastBlue),
            ) {
                Text("Upload PNG")
            }
        }

        LabeledSliderRow(
            label = "Resize (Scale)",
            value = layer.scale,
            valueRange = 0.2f..1.4f,
            valueLabel = "${(layer.scale * 100).toInt()}%",
            onValueChange = { onChange(layer.copy(scale = it)) },
        )
        LabeledSliderRow(
            label = "Horizontal Position (X)",
            value = layer.normalizedX,
            valueRange = 0.05f..0.95f,
            valueLabel = "${(layer.normalizedX * 100).toInt()}%",
            onValueChange = { onChange(layer.copy(normalizedX = it)) },
        )
        LabeledSliderRow(
            label = "Vertical Position (Y)",
            value = layer.normalizedY,
            valueRange = 0.04f..0.96f,
            valueLabel = "${(layer.normalizedY * 100).toInt()}%",
            onValueChange = { onChange(layer.copy(normalizedY = it)) },
        )
        LabeledSliderRow(
            label = "Opacity",
            value = layer.opacity,
            valueRange = 0.05f..1.0f,
            valueLabel = "${(layer.opacity * 100).toInt()}%",
            onValueChange = { onChange(layer.copy(opacity = it)) },
        )

        if (showPersistentToggle) {
            LabeledToggleRow(
                label = "Persistent Display Throughout Video",
                subtitle = "Keeps footer visible across the entire video duration",
                checked = layer.persistentDisplay,
                onCheckedChange = { persistent ->
                    onChange(
                        layer.copy(
                            persistentDisplay = persistent,
                            applyThroughoutVideo = persistent || layer.applyThroughoutVideo,
                            startTimeMs = if (persistent) 0L else layer.startTimeMs,
                            endTimeMs = if (persistent) projectDurationMs else layer.endTimeMs,
                        ),
                    )
                },
            )
        }

        LabeledToggleRow(
            label = "Apply Throughout Video",
            checked = layer.applyThroughoutVideo,
            onCheckedChange = { applyAll ->
                onChange(
                    layer.copy(
                        applyThroughoutVideo = applyAll,
                        startTimeMs = if (applyAll) 0L else layer.startTimeMs,
                        endTimeMs = if (applyAll) projectDurationMs else layer.endTimeMs,
                    ),
                )
            },
        )

        if (!layer.applyThroughoutVideo && !(showPersistentToggle && layer.persistentDisplay)) {
            TimingSliders(
                startTimeMs = layer.startTimeMs,
                endTimeMs = layer.endTimeMs,
                projectDurationMs = projectDurationMs,
                onStartChange = { onChange(layer.copy(startTimeMs = it.coerceAtMost(layer.endTimeMs - 200L))) },
                onEndChange = { onChange(layer.copy(endTimeMs = it.coerceAtLeast(layer.startTimeMs + 200L))) },
            )
        }
    }
}

@Composable
private fun LoopingAudioLayerEditor(
    layer: LoopingAudioLayer,
    projectDurationMs: Long,
    onChange: (LoopingAudioLayer) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = MediaImporter.inspectPickedUri(context, uri, MediaType.AUDIO)
                val effectiveDuration = if (asset.durationMs > 500L) asset.durationMs else 15_000L
                onChange(
                    layer.copy(
                        enabled = true,
                        assetUri = asset.uriString,
                        presetId = null,
                        displayName = asset.displayName,
                        trimStartMs = 0L,
                        trimEndMs = effectiveDuration,
                    ),
                )
            }
        }
    }

    EditorSectionCard(title = "Looping Background Sound (${layer.displayName})") {
        LabeledToggleRow(
            label = "Enable Background Sound",
            checked = layer.enabled,
            onCheckedChange = { onChange(layer.copy(enabled = it)) },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(layer.displayName, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Button(
                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastBlue),
            ) {
                Text("Upload Audio")
            }
        }

        Text("Default News Background Sounds", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BuiltInStudioCatalog.studioAudioBeds, key = { it.id }) { audio ->
                FilterChip(
                    selected = layer.presetId == audio.id && layer.assetUri == null,
                    onClick = {
                        onChange(
                            layer.copy(
                                enabled = true,
                                presetId = audio.id,
                                assetUri = null,
                                displayName = audio.name,
                                trimStartMs = 0L,
                                trimEndMs = audio.defaultDurationMs,
                            ),
                        )
                    },
                    label = { Text(audio.name) },
                )
            }
        }

        LabeledSliderRow(
            label = "Volume",
            value = layer.volume,
            valueRange = 0f..1f,
            valueLabel = "${(layer.volume * 100).toInt()}%",
            onValueChange = { onChange(layer.copy(volume = it)) },
        )

        val maxTrim = maxOf(layer.trimEndMs, 30_000L).toFloat()
        LabeledSliderRow(
            label = "Trim Audio Start",
            value = layer.trimStartMs.toFloat(),
            valueRange = 0f..(layer.trimEndMs - 500L).coerceAtLeast(500L).toFloat(),
            valueLabel = formatDurationMs(layer.trimStartMs),
            onValueChange = { onChange(layer.copy(trimStartMs = it.toLong())) },
        )
        LabeledSliderRow(
            label = "Trim Audio End",
            value = layer.trimEndMs.toFloat(),
            valueRange = (layer.trimStartMs + 500L).toFloat()..maxTrim,
            valueLabel = formatDurationMs(layer.trimEndMs),
            onValueChange = { onChange(layer.copy(trimEndMs = it.toLong())) },
        )

        LabeledSliderRow(
            label = "Fade-In Duration",
            value = layer.fadeInMs.toFloat(),
            valueRange = 0f..4000f,
            valueLabel = "${layer.fadeInMs} ms",
            onValueChange = { onChange(layer.copy(fadeInMs = it.toLong())) },
        )
        LabeledSliderRow(
            label = "Fade-Out Duration",
            value = layer.fadeOutMs.toFloat(),
            valueRange = 0f..4000f,
            valueLabel = "${layer.fadeOutMs} ms",
            onValueChange = { onChange(layer.copy(fadeOutMs = it.toLong())) },
        )

        LabeledToggleRow(
            label = "Loop Audio Smoothly",
            subtitle = "Restarts automatically at end without gaps or clicks",
            checked = layer.loopEnabled,
            onCheckedChange = { onChange(layer.copy(loopEnabled = it)) },
        )

        LabeledToggleRow(
            label = "Apply Throughout Video",
            checked = layer.applyThroughoutVideo,
            onCheckedChange = { applyAll ->
                onChange(
                    layer.copy(
                        applyThroughoutVideo = applyAll,
                        startTimeMs = if (applyAll) 0L else layer.startTimeMs,
                        endTimeMs = if (applyAll) projectDurationMs else layer.endTimeMs,
                    ),
                )
            },
        )

        if (!layer.applyThroughoutVideo) {
            TimingSliders(
                startTimeMs = layer.startTimeMs,
                endTimeMs = layer.endTimeMs,
                projectDurationMs = projectDurationMs,
                onStartChange = { onChange(layer.copy(startTimeMs = it.coerceAtMost(layer.endTimeMs - 500L))) },
                onEndChange = { onChange(layer.copy(endTimeMs = it.coerceAtLeast(layer.startTimeMs + 500L))) },
            )
        }
    }
}

@Composable
private fun TimingSliders(
    startTimeMs: Long,
    endTimeMs: Long,
    projectDurationMs: Long,
    onStartChange: (Long) -> Unit,
    onEndChange: (Long) -> Unit,
) {
    val maxMs = projectDurationMs.coerceAtLeast(1000L).toFloat()
    LabeledSliderRow(
        label = "Timeline Start",
        value = startTimeMs.toFloat(),
        valueRange = 0f..maxMs,
        valueLabel = formatDurationMs(startTimeMs),
        onValueChange = { onStartChange(it.toLong()) },
    )
    LabeledSliderRow(
        label = "Timeline End",
        value = endTimeMs.toFloat(),
        valueRange = 0f..maxMs,
        valueLabel = formatDurationMs(endTimeMs),
        onValueChange = { onEndChange(it.toLong()) },
    )
}

@Composable
private fun SaveBrandingPresetDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, description: String) -> Unit,
) {
    var name by remember { mutableStateOf("HMORIX NEWS CUSTOM") }
    var description by remember { mutableStateOf("Custom background, header, footer & looping audio") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HmorixColors.Surface,
        title = { Text("Save News Branding Preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description) },
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
            ) {
                Text("Save Preset")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
