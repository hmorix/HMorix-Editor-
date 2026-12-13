package com.hmorix.editor.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hmorix.editor.core.data.BrandingPresetRepository
import com.hmorix.editor.core.data.BuiltInStudioCatalog
import com.hmorix.editor.core.data.ProjectRepository
import com.hmorix.editor.core.data.StudioAudioPreset
import com.hmorix.editor.core.data.StudioBackgroundPreset
import com.hmorix.editor.core.model.BackgroundReplacementConfig
import com.hmorix.editor.core.model.BackgroundSourceType
import com.hmorix.editor.core.model.BroadcastOverlays
import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.MediaOverlayItem
import com.hmorix.editor.core.model.MediaType
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.PresenterConfig
import com.hmorix.editor.core.model.TimelineClip
import com.hmorix.editor.core.model.TrackType
import com.hmorix.editor.core.model.TransitionSpec
import com.hmorix.editor.feature.branding.BrandingStateReducer
import com.hmorix.editor.feature.timeline.TimelineStateReducer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class EditorToolTab(val label: String) {
    BRANDING("Branding"),
    TIMELINE("Timeline"),
    MEDIA("Media"),
    GRAPHICS("Graphics"),
    AUDIO("Audio"),
    PRESENTER("Presenter"),
}

data class EditorUiState(
    val project: NewsProject? = null,
    val presets: List<NewsBrandingPreset> = BuiltInStudioCatalog.builtInPresets,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val activeTab: EditorToolTab = EditorToolTab.BRANDING,
    val mainVideoVolume: Float = 1.0f,
    val voiceOverVolume: Float = 1.0f,
)

class EditorViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val presetRepository: BrandingPresetRepository,
) : ViewModel() {

    private val _project = MutableStateFlow<NewsProject?>(null)
    private val _playheadMs = MutableStateFlow(0L)
    private val _isPlaying = MutableStateFlow(false)
    private val _activeTab = MutableStateFlow(EditorToolTab.BRANDING)

    private var playbackJob: Job? = null
    private var saveJob: Job? = null

    val uiState: StateFlow<EditorUiState> = combine(
        _project,
        presetRepository.presets,
        _playheadMs,
        _isPlaying,
        _activeTab,
    ) { project, presets, playhead, playing, tab ->
        EditorUiState(
            project = project,
            presets = presets,
            playheadMs = playhead,
            isPlaying = playing,
            activeTab = tab,
            mainVideoVolume = project?.mainVideoVolume ?: 1.0f,
            voiceOverVolume = project?.voiceOverVolume ?: 1.0f,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EditorUiState())

    init {
        viewModelScope.launch {
            presetRepository.loadAll()
            _project.value = projectRepository.getById(projectId)
        }
    }

    fun selectTab(tab: EditorToolTab) {
        _activeTab.value = tab
    }

    fun seekTo(ms: Long) {
        val duration = _project.value?.totalDurationMs ?: 30_000L
        _playheadMs.value = ms.coerceIn(0L, duration)
    }

    fun togglePlayback() {
        val next = !_isPlaying.value
        _isPlaying.value = next
        playbackJob?.cancel()
        if (next) {
            playbackJob = viewModelScope.launch {
                while (_isPlaying.value) {
                    delay(100L)
                    val duration = _project.value?.totalDurationMs ?: 30_000L
                    val advanced = _playheadMs.value + 100L
                    _playheadMs.value = if (advanced >= duration) 0L else advanced
                }
            }
        }
    }

    fun updateBranding(config: NewsBrandingConfig) {
        updateProject { project ->
            TimelineStateReducer.syncBrandingToTracks(project, config)
        }
    }

    fun applyBrandingPreset(preset: NewsBrandingPreset) {
        updateProject { project ->
            val applied = BrandingStateReducer.applyPreset(preset, project.totalDurationMs)
            TimelineStateReducer.syncBrandingToTracks(project, applied)
        }
    }

    fun saveBrandingPreset(name: String, description: String) {
        val config = _project.value?.brandingConfig ?: return
        viewModelScope.launch {
            val saved = presetRepository.saveCustomPreset(name, description, config)
            updateBranding(config.copy(activePresetId = saved.id, activePresetName = saved.name))
        }
    }

    fun deleteBrandingPreset(presetId: String) {
        viewModelScope.launch { presetRepository.deleteCustomPreset(presetId) }
    }

    fun addImportedAsset(asset: MediaAsset) {
        updateProject { project ->
            project.copy(importedAssets = listOf(asset) + project.importedAssets)
        }
    }

    fun addAssetToMainVideo(asset: MediaAsset) {
        updateProject { project ->
            TimelineStateReducer.addClipFromAsset(project, asset, TrackType.MAIN_VIDEO, _playheadMs.value)
        }
    }

    fun addAssetAsOverlay(asset: MediaAsset) {
        updateProject { project ->
            val overlay = MediaOverlayItem(
                id = UUID.randomUUID().toString(),
                assetId = asset.id,
                uriString = asset.uriString,
                displayName = asset.displayName,
                isVideo = asset.type == MediaType.VIDEO,
                startTimeMs = _playheadMs.value,
                endTimeMs = (_playheadMs.value + 6_000L).coerceAtMost(project.totalDurationMs),
            )
            val withOverlay = project.copy(
                overlays = project.overlays.copy(mediaOverlays = project.overlays.mediaOverlays + overlay),
            )
            TimelineStateReducer.addClipFromAsset(withOverlay, asset, TrackType.MEDIA_OVERLAY, _playheadMs.value)
        }
    }

    fun selectStudioBackground(preset: StudioBackgroundPreset) {
        val current = _project.value?.brandingConfig ?: return
        val updated = BrandingStateReducer.updateBackground(current) { bg ->
            bg.copy(
                enabled = true,
                sourceType = if (preset.animated) BackgroundSourceType.ANIMATED_BACKGROUND else BackgroundSourceType.STUDIO_PRESET,
                presetId = preset.id,
                assetUri = null,
                displayName = preset.name,
            )
        }
        updateBranding(updated)
    }

    fun selectStudioAudio(preset: StudioAudioPreset) {
        val current = _project.value?.brandingConfig ?: return
        val updated = BrandingStateReducer.updateBackgroundAudio(current) { audio ->
            audio.copy(
                enabled = true,
                presetId = preset.id,
                assetUri = null,
                displayName = preset.name,
                trimStartMs = 0L,
                trimEndMs = preset.defaultDurationMs,
            )
        }
        updateBranding(updated)
    }

    fun addVoiceOverClip(asset: MediaAsset) {
        updateProject { project ->
            val withAsset = project.copy(importedAssets = listOf(asset) + project.importedAssets)
            TimelineStateReducer.addClipFromAsset(withAsset, asset, TrackType.VOICE_OVER, _playheadMs.value)
        }
    }

    fun addSfxClip(asset: MediaAsset) {
        updateProject { project ->
            TimelineStateReducer.addClipFromAsset(project, asset, TrackType.SFX, _playheadMs.value)
        }
    }

    fun updateMainVideoVolume(vol: Float) {
        updateProject { it.copy(mainVideoVolume = vol.coerceIn(0f, 1f)) }
    }

    fun updateVoiceOverVolume(vol: Float) {
        updateProject { it.copy(voiceOverVolume = vol.coerceIn(0f, 1f)) }
    }

    fun updateBackgroundAudioVolume(vol: Float) {
        val current = _project.value?.brandingConfig ?: return
        updateBranding(BrandingStateReducer.updateBackgroundAudio(current) { it.copy(volume = vol) })
    }

    fun updateClip(clip: TimelineClip) {
        updateProject { TimelineStateReducer.upsertClip(it, clip) }
    }

    fun splitClip(clipId: String) {
        updateProject { TimelineStateReducer.splitClipAt(it, clipId, _playheadMs.value) }
    }

    fun deleteClip(clipId: String) {
        updateProject { TimelineStateReducer.deleteClip(it, clipId) }
    }

    fun toggleApplyThroughout(clipId: String) {
        updateProject { TimelineStateReducer.toggleApplyThroughoutVideo(it, clipId) }
    }

    fun updateTransition(clipId: String, spec: TransitionSpec) {
        updateProject { TimelineStateReducer.updateTransition(it, clipId, spec) }
    }

    fun toggleTrackMute(trackId: String) {
        updateProject { TimelineStateReducer.toggleTrackMute(it, trackId) }
    }

    fun updateOverlays(overlays: BroadcastOverlays) {
        updateProject { it.copy(overlays = overlays) }
    }

    fun updatePresenter(presenter: PresenterConfig) {
        updateProject { it.copy(presenterConfig = presenter) }
    }

    fun updateBgReplacement(bgReplacement: BackgroundReplacementConfig) {
        updateProject { it.copy(backgroundReplacement = bgReplacement) }
    }

    private fun updateProject(transform: (NewsProject) -> NewsProject) {
        val current = _project.value ?: return
        val updated = transform(current)
        _project.value = updated
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            projectRepository.saveProject(updated)
        }
    }

    class Factory(
        private val projectId: String,
        private val projectRepository: ProjectRepository,
        private val presetRepository: BrandingPresetRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(projectId, projectRepository, presetRepository) as T
        }
    }
}
