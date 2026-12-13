package com.hmorix.editor.core.data

import android.content.Context
import com.hmorix.editor.core.model.AspectRatio
import com.hmorix.editor.core.model.BroadcastOverlays
import com.hmorix.editor.core.model.HeadlineOverlay
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.NewsTemplate
import com.hmorix.editor.core.model.NewsTickerConfig
import com.hmorix.editor.core.model.TimelineClip
import com.hmorix.editor.core.model.TimelineTrack
import com.hmorix.editor.core.model.TrackType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import java.util.UUID

/** Repository managing local persistence of HMORIX EDITOR projects. */
class ProjectRepository(context: Context) {

    private val store = AtomicJsonStore(
        context = context.applicationContext,
        fileName = "hmorix_projects.json",
        serializer = ListSerializer(NewsProject.serializer()),
        defaultValue = { emptyList() },
    )

    private val _projects = MutableStateFlow<List<NewsProject>>(emptyList())
    val projects: Flow<List<NewsProject>> = _projects.asStateFlow()

    suspend fun loadAll(): List<NewsProject> {
        val loaded = store.read().sortedByDescending { it.updatedAtEpochMs }
        _projects.value = loaded
        return loaded
    }

    suspend fun getById(projectId: String): NewsProject? {
        if (_projects.value.isEmpty()) loadAll()
        return _projects.value.firstOrNull { it.id == projectId }
    }

    suspend fun createProject(
        title: String,
        aspectRatio: AspectRatio,
        template: NewsTemplate,
        initialPreset: NewsBrandingPreset?,
    ): NewsProject {
        val now = System.currentTimeMillis()
        val defaultDuration = 30_000L
        val branding = (initialPreset?.config ?: NewsBrandingConfig()).syncToDuration(defaultDuration)
        val project = NewsProject(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "${template.displayName} Project" },
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            aspectRatio = aspectRatio,
            template = template,
            totalDurationMs = defaultDuration,
            tracks = createDefaultTracks(branding, defaultDuration),
            brandingConfig = branding,
            overlays = BroadcastOverlays(
                headline = HeadlineOverlay(
                    enabled = true,
                    text = template.defaultHeadline,
                    backgroundHex = template.accentHex,
                    endTimeMs = defaultDuration,
                ),
                ticker = NewsTickerConfig(
                    enabled = true,
                    text = template.defaultTickerText,
                    accentHex = template.accentHex,
                ),
            ),
        )
        saveProject(project)
        return project
    }

    suspend fun saveProject(project: NewsProject) {
        val current = store.read().toMutableList()
        val stamped = project.copy(updatedAtEpochMs = System.currentTimeMillis())
        val index = current.indexOfFirst { it.id == project.id }
        if (index >= 0) {
            current[index] = stamped
        } else {
            current.add(0, stamped)
        }
        val sorted = current.sortedByDescending { it.updatedAtEpochMs }
        store.write(sorted)
        _projects.value = sorted
    }

    suspend fun duplicateProject(projectId: String): NewsProject? {
        val source = getById(projectId) ?: return null
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            title = "${source.title} (Copy)",
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        saveProject(copy)
        return copy
    }

    suspend fun deleteProject(projectId: String) {
        val updated = store.read().filterNot { it.id == projectId }
        store.write(updated)
        _projects.value = updated
    }

    companion object {
        fun createDefaultTracks(
            branding: NewsBrandingConfig,
            durationMs: Long,
        ): List<TimelineTrack> {
            return TrackType.entries.map { type ->
                val clips = when (type) {
                    TrackType.BACKGROUND -> if (branding.background.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_bg_default",
                                uriString = branding.background.assetUri,
                                label = branding.background.displayName,
                                trackType = TrackType.BACKGROUND,
                                startTimeMs = branding.background.startTimeMs,
                                endTimeMs = if (branding.background.applyThroughoutVideo) durationMs else branding.background.endTimeMs,
                                loopToFillDuration = branding.background.loopEnabled,
                                applyThroughoutVideo = branding.background.applyThroughoutVideo,
                            ),
                        )
                    } else emptyList()
                    TrackType.HEADER -> if (branding.header.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_header_default",
                                uriString = branding.header.assetUri,
                                label = branding.header.displayName,
                                trackType = TrackType.HEADER,
                                startTimeMs = branding.header.startTimeMs,
                                endTimeMs = if (branding.header.applyThroughoutVideo) durationMs else branding.header.endTimeMs,
                                applyThroughoutVideo = branding.header.applyThroughoutVideo,
                            ),
                        )
                    } else emptyList()
                    TrackType.FOOTER -> if (branding.footer.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_footer_default",
                                uriString = branding.footer.assetUri,
                                label = branding.footer.displayName,
                                trackType = TrackType.FOOTER,
                                startTimeMs = branding.footer.startTimeMs,
                                endTimeMs = if (branding.footer.applyThroughoutVideo || branding.footer.persistentDisplay) durationMs else branding.footer.endTimeMs,
                                applyThroughoutVideo = branding.footer.applyThroughoutVideo,
                            ),
                        )
                    } else emptyList()
                    TrackType.BACKGROUND_SOUND -> if (branding.backgroundAudio.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_bgsound_default",
                                uriString = branding.backgroundAudio.assetUri,
                                label = branding.backgroundAudio.displayName,
                                trackType = TrackType.BACKGROUND_SOUND,
                                startTimeMs = branding.backgroundAudio.startTimeMs,
                                endTimeMs = if (branding.backgroundAudio.applyThroughoutVideo) durationMs else branding.backgroundAudio.endTimeMs,
                                sourceTrimStartMs = branding.backgroundAudio.trimStartMs,
                                sourceTrimEndMs = branding.backgroundAudio.trimEndMs,
                                loopToFillDuration = branding.backgroundAudio.loopEnabled,
                                applyThroughoutVideo = branding.backgroundAudio.applyThroughoutVideo,
                                volume = branding.backgroundAudio.volume,
                            ),
                        )
                    } else emptyList()
                    else -> emptyList()
                }
                TimelineTrack(
                    id = "track_${type.name.lowercase()}",
                    type = type,
                    label = type.label,
                    clips = clips,
                )
            }
        }
    }
}

private fun NewsBrandingConfig.syncToDuration(durationMs: Long): NewsBrandingConfig = copy(
    background = if (background.applyThroughoutVideo) background.copy(startTimeMs = 0L, endTimeMs = durationMs) else background,
    header = if (header.applyThroughoutVideo) header.copy(startTimeMs = 0L, endTimeMs = durationMs) else header,
    footer = if (footer.applyThroughoutVideo || footer.persistentDisplay) footer.copy(startTimeMs = 0L, endTimeMs = durationMs) else footer,
    backgroundAudio = if (backgroundAudio.applyThroughoutVideo) backgroundAudio.copy(startTimeMs = 0L, endTimeMs = durationMs) else backgroundAudio,
)
