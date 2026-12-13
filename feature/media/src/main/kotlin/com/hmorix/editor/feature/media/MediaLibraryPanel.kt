package com.hmorix.editor.feature.media

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hmorix.editor.core.data.BuiltInStudioCatalog
import com.hmorix.editor.core.data.StudioAudioPreset
import com.hmorix.editor.core.data.StudioBackgroundPreset
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.MediaType
import kotlinx.coroutines.launch

/** Reusable media import buttons + project asset list + built-in studio media catalog. */
@Composable
fun MediaLibraryPanel(
    importedAssets: List<MediaAsset>,
    onAssetImported: (MediaAsset) -> Unit,
    onSelectAssetForMainVideo: (MediaAsset) -> Unit,
    onSelectAssetAsOverlay: (MediaAsset) -> Unit,
    onSelectStudioBackground: (StudioBackgroundPreset) -> Unit,
    onSelectStudioAudio: (StudioAudioPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun launchImport(uri: Uri?, type: MediaType) {
        if (uri == null) return
        scope.launch {
            val asset = MediaImporter.inspectPickedUri(context, uri, type)
            onAssetImported(asset)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        launchImport(uri, MediaType.VIDEO)
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        launchImport(uri, MediaType.IMAGE)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        launchImport(uri, MediaType.AUDIO)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            EditorSectionCard(title = "Import Media") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ImportButton(
                        label = "Video",
                        onClick = { videoPicker.launch(arrayOf("video/*")) },
                        modifier = Modifier.weight(1f),
                    )
                    ImportButton(
                        label = "Photo / PNG",
                        onClick = { imagePicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f),
                    )
                    ImportButton(
                        label = "Audio",
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (importedAssets.isNotEmpty()) {
            item {
                Text(
                    text = "Imported Project Media (${importedAssets.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            items(importedAssets, key = { it.id }) { asset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HmorixColors.SurfaceElevated)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when (asset.type) {
                            MediaType.VIDEO, MediaType.ANIMATED_BACKGROUND -> Icons.Default.VideoFile
                            MediaType.IMAGE -> Icons.Default.Image
                            MediaType.AUDIO -> Icons.Default.AudioFile
                        },
                        contentDescription = null,
                        tint = HmorixColors.BroadcastBlue,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = asset.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        val info = buildString {
                            append(asset.type.name)
                            if (asset.durationMs > 0L) append(" • ${formatDurationMs(asset.durationMs)}")
                            if (asset.width > 0) append(" • ${asset.width}x${asset.height}")
                        }
                        Text(text = info, style = MaterialTheme.typography.labelMedium)
                    }
                    if (asset.type == MediaType.VIDEO) {
                        Button(
                            onClick = { onSelectAssetForMainVideo(asset) },
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                        ) { Text("Add Clip") }
                    } else if (asset.type == MediaType.IMAGE) {
                        Button(
                            onClick = { onSelectAssetAsOverlay(asset) },
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastBlue),
                        ) { Text("Overlay") }
                    }
                }
            }
        }

        item {
            Text(text = "Default News Studio Backgrounds", style = MaterialTheme.typography.titleSmall)
        }
        items(BuiltInStudioCatalog.studioBackgrounds, key = { it.id }) { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(HmorixColors.SurfaceElevated)
                    .clickable { onSelectStudioBackground(preset) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp, 32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(preset.primaryColorHex), Color(preset.secondaryColorHex)),
                            ),
                        ),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = preset.name, style = MaterialTheme.typography.bodyMedium)
                    Text(text = preset.subtitle, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = if (preset.animated) "Animated" else "Static",
                    style = MaterialTheme.typography.labelMedium,
                    color = HmorixColors.BroadcastTeal,
                )
            }
        }

        item {
            Text(text = "Default News Background Sounds", style = MaterialTheme.typography.titleSmall)
        }
        items(BuiltInStudioCatalog.studioAudioBeds, key = { it.id }) { audio ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(HmorixColors.SurfaceElevated)
                    .clickable { onSelectStudioAudio(audio) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.AudioFile, contentDescription = null, tint = HmorixColors.BroadcastTeal)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = audio.name, style = MaterialTheme.typography.bodyMedium)
                    Text(text = "${audio.description} • ${audio.tempoBpm} BPM", style = MaterialTheme.typography.labelMedium)
                }
                Text("Use", style = MaterialTheme.typography.labelMedium, color = HmorixColors.BroadcastRed)
            }
        }
    }
}

@Composable
private fun ImportButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.SurfaceHighlight),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = HmorixColors.TextPrimary)
    }
}
