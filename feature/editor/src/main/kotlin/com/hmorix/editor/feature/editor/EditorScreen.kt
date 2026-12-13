package com.hmorix.editor.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.feature.audio.AudioStudioPanel
import com.hmorix.editor.feature.branding.BrandingPanel
import com.hmorix.editor.feature.media.MediaLibraryPanel
import com.hmorix.editor.feature.timeline.TimelinePanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onExportClick: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val project = state.project

    Scaffold(
        containerColor = HmorixColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(project?.title ?: "Editor", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        if (project != null) {
                            Text(
                                text = "${project.aspectRatio.label} • ${project.brandingConfig.activePresetName ?: "Custom"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = HmorixColors.BroadcastTeal,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (project != null) {
                        Button(
                            onClick = { onExportClick(project.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Text(" Export")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = HmorixColors.Surface),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = HmorixColors.Surface) {
                EditorToolTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {},
                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        if (project == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Loading project...", style = MaterialTheme.typography.bodyMedium)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Preview area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 280.dp)
                    .background(HmorixColors.Background)
                    .padding(top = 6.dp),
            ) {
                BroadcastPreviewCanvas(
                    project = project,
                    playheadMs = state.playheadMs,
                    isPlaying = state.isPlaying,
                    mainVideoVolume = state.mainVideoVolume,
                )
            }

            // Transport bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HmorixColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::togglePlayback) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = HmorixColors.BroadcastRed,
                    )
                }
                Text(
                    text = "${formatDurationMs(state.playheadMs)} / ${formatDurationMs(project.totalDurationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            // Active Tool Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                when (state.activeTab) {
                    EditorToolTab.BRANDING -> BrandingPanel(
                        config = project.brandingConfig,
                        projectDurationMs = project.totalDurationMs,
                        presets = state.presets,
                        onConfigChange = viewModel::updateBranding,
                        onApplyPreset = viewModel::applyBrandingPreset,
                        onSavePreset = viewModel::saveBrandingPreset,
                        onDeletePreset = viewModel::deleteBrandingPreset,
                    )
                    EditorToolTab.TIMELINE -> TimelinePanel(
                        project = project,
                        playheadMs = state.playheadMs,
                        onSeekMs = viewModel::seekTo,
                        onUpdateClip = viewModel::updateClip,
                        onSplitClip = viewModel::splitClip,
                        onDeleteClip = viewModel::deleteClip,
                        onToggleApplyThroughout = viewModel::toggleApplyThroughout,
                        onUpdateTransition = viewModel::updateTransition,
                        onToggleTrackMute = viewModel::toggleTrackMute,
                    )
                    EditorToolTab.MEDIA -> MediaLibraryPanel(
                        importedAssets = project.importedAssets,
                        onAssetImported = viewModel::addImportedAsset,
                        onSelectAssetForMainVideo = viewModel::addAssetToMainVideo,
                        onSelectAssetAsOverlay = viewModel::addAssetAsOverlay,
                        onSelectStudioBackground = viewModel::selectStudioBackground,
                        onSelectStudioAudio = viewModel::selectStudioAudio,
                    )
                    EditorToolTab.GRAPHICS -> OverlaysAndScriptPanel(
                        overlays = project.overlays,
                        projectDurationMs = project.totalDurationMs,
                        onOverlaysChange = viewModel::updateOverlays,
                    )
                    EditorToolTab.AUDIO -> AudioStudioPanel(
                        backgroundAudio = project.brandingConfig.backgroundAudio,
                        mainVideoVolume = state.mainVideoVolume,
                        voiceOverVolume = state.voiceOverVolume,
                        onMainVideoVolumeChange = viewModel::updateMainVideoVolume,
                        onVoiceOverVolumeChange = viewModel::updateVoiceOverVolume,
                        onBackgroundAudioVolumeChange = viewModel::updateBackgroundAudioVolume,
                        onVoiceOverRecorded = viewModel::addVoiceOverClip,
                        onAddSoundEffect = viewModel::addSfxClip,
                    )
                    EditorToolTab.PRESENTER -> PresenterAndBgPanel(
                        presenter = project.presenterConfig,
                        bgReplacement = project.backgroundReplacement,
                        onPresenterChange = viewModel::updatePresenter,
                        onBgReplacementChange = viewModel::updateBgReplacement,
                    )
                }
            }
        }
    }
}
