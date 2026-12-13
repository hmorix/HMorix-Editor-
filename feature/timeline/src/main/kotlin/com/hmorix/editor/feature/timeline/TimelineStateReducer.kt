package com.hmorix.editor.feature.timeline

import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.TimelineClip
import com.hmorix.editor.core.model.TimelineTrack
import com.hmorix.editor.core.model.TrackType
import com.hmorix.editor.core.model.TransitionSpec
import java.util.UUID

/** Pure timeline state mutations for clips, tracks, branding sync, and transitions. */
object TimelineStateReducer {

    fun addClipFromAsset(
        project: NewsProject,
        asset: MediaAsset,
        trackType: TrackType,
        atTimeMs: Long,
    ): NewsProject {
        val defaultLen = if (asset.durationMs > 500L) asset.durationMs else 6_000L
        val track = project.tracks.firstOrNull { it.type == trackType }
        val startMs = if (trackType == TrackType.MAIN_VIDEO && track != null && track.clips.isNotEmpty()) {
            track.clips.maxOf { it.endTimeMs }
        } else {
            atTimeMs.coerceAtLeast(0L)
        }
        val clip = TimelineClip(
            id = UUID.randomUUID().toString(),
            assetId = asset.id,
            uriString = asset.uriString,
            label = asset.displayName,
            trackType = trackType,
            startTimeMs = startMs,
            endTimeMs = startMs + defaultLen,
            sourceTrimStartMs = 0L,
            sourceTrimEndMs = defaultLen,
        )
        return upsertClip(project, clip)
    }

    fun upsertClip(project: NewsProject, clip: TimelineClip): NewsProject {
        val updatedTracks = project.tracks.map { track ->
            if (track.type != clip.trackType) {
                track
            } else {
                val existingIdx = track.clips.indexOfFirst { it.id == clip.id }
                val updatedClips = track.clips.toMutableList().apply {
                    if (existingIdx >= 0) set(existingIdx, clip) else add(clip)
                }.sortedBy { it.startTimeMs }
                track.copy(clips = updatedClips)
            }
        }
        val maxEnd = updatedTracks.flatMap { it.clips }.maxOfOrNull { it.endTimeMs } ?: project.totalDurationMs
        return project.copy(
            tracks = updatedTracks,
            totalDurationMs = maxOf(project.totalDurationMs, maxEnd, 5_000L),
        )
    }

    fun splitClipAt(project: NewsProject, clipId: String, playheadMs: Long): NewsProject {
        val target = project.tracks.flatMap { it.clips }.firstOrNull { it.id == clipId } ?: return project
        if (playheadMs <= target.startTimeMs + 300L || playheadMs >= target.endTimeMs - 300L) return project

        val firstOffset = playheadMs - target.startTimeMs
        val left = target.copy(
            endTimeMs = playheadMs,
            sourceTrimEndMs = target.sourceTrimStartMs + firstOffset,
            applyThroughoutVideo = false,
        )
        val right = target.copy(
            id = UUID.randomUUID().toString(),
            startTimeMs = playheadMs,
            sourceTrimStartMs = target.sourceTrimStartMs + firstOffset,
            applyThroughoutVideo = false,
        )
        val updatedTracks = project.tracks.map { track ->
            if (track.type != target.trackType) track
            else track.copy(
                clips = track.clips.flatMap { if (it.id == clipId) listOf(left, right) else listOf(it) },
            )
        }
        return project.copy(tracks = updatedTracks)
    }

    fun deleteClip(project: NewsProject, clipId: String): NewsProject {
        val updatedTracks = project.tracks.map { track ->
            track.copy(clips = track.clips.filterNot { it.id == clipId })
        }
        return project.copy(tracks = updatedTracks)
    }

    fun toggleApplyThroughoutVideo(project: NewsProject, clipId: String): NewsProject {
        val clip = project.tracks.flatMap { it.clips }.firstOrNull { it.id == clipId } ?: return project
        val applyAll = !clip.applyThroughoutVideo
        val updatedClip = clip.copy(
            applyThroughoutVideo = applyAll,
            loopToFillDuration = applyAll || clip.trackType == TrackType.BACKGROUND || clip.trackType == TrackType.BACKGROUND_SOUND,
            startTimeMs = if (applyAll) 0L else clip.startTimeMs,
            endTimeMs = if (applyAll) project.totalDurationMs else minOf(clip.endTimeMs, project.totalDurationMs),
        )
        val updatedProject = upsertClip(project, updatedClip)
        val syncedBranding = syncClipBackToBranding(updatedProject.brandingConfig, updatedClip)
        return updatedProject.copy(brandingConfig = syncedBranding)
    }

    fun updateTransition(project: NewsProject, clipId: String, transition: TransitionSpec): NewsProject {
        val clip = project.tracks.flatMap { it.clips }.firstOrNull { it.id == clipId } ?: return project
        return upsertClip(project, clip.copy(transitionOut = transition))
    }

    fun toggleTrackMute(project: NewsProject, trackId: String): NewsProject {
        return project.copy(
            tracks = project.tracks.map { if (it.id == trackId) it.copy(muted = !it.muted) else it },
        )
    }

    /** Keeps dedicated Background, Header, Footer, and BG Sound tracks aligned with NewsBrandingConfig. */
    fun syncBrandingToTracks(project: NewsProject, branding: NewsBrandingConfig): NewsProject {
        val duration = project.totalDurationMs
        val syncedTracks = project.tracks.map { track ->
            when (track.type) {
                TrackType.BACKGROUND -> track.copy(
                    clips = if (branding.background.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_bg_branding",
                                uriString = branding.background.assetUri,
                                label = branding.background.displayName,
                                trackType = TrackType.BACKGROUND,
                                startTimeMs = if (branding.background.applyThroughoutVideo) 0L else branding.background.startTimeMs,
                                endTimeMs = if (branding.background.applyThroughoutVideo) duration else branding.background.endTimeMs,
                                loopToFillDuration = branding.background.loopEnabled,
                                applyThroughoutVideo = branding.background.applyThroughoutVideo,
                            ),
                        )
                    } else emptyList(),
                )
                TrackType.HEADER -> track.copy(
                    clips = if (branding.header.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_header_branding",
                                uriString = branding.header.assetUri,
                                label = branding.header.displayName,
                                trackType = TrackType.HEADER,
                                startTimeMs = if (branding.header.applyThroughoutVideo) 0L else branding.header.startTimeMs,
                                endTimeMs = if (branding.header.applyThroughoutVideo) duration else branding.header.endTimeMs,
                                applyThroughoutVideo = branding.header.applyThroughoutVideo,
                            ),
                        )
                    } else emptyList(),
                )
                TrackType.FOOTER -> track.copy(
                    clips = if (branding.footer.enabled) {
                        val full = branding.footer.applyThroughoutVideo || branding.footer.persistentDisplay
                        listOf(
                            TimelineClip(
                                id = "clip_footer_branding",
                                uriString = branding.footer.assetUri,
                                label = branding.footer.displayName,
                                trackType = TrackType.FOOTER,
                                startTimeMs = if (full) 0L else branding.footer.startTimeMs,
                                endTimeMs = if (full) duration else branding.footer.endTimeMs,
                                applyThroughoutVideo = full,
                            ),
                        )
                    } else emptyList(),
                )
                TrackType.BACKGROUND_SOUND -> track.copy(
                    clips = if (branding.backgroundAudio.enabled) {
                        listOf(
                            TimelineClip(
                                id = "clip_bgsound_branding",
                                uriString = branding.backgroundAudio.assetUri,
                                label = branding.backgroundAudio.displayName,
                                trackType = TrackType.BACKGROUND_SOUND,
                                startTimeMs = if (branding.backgroundAudio.applyThroughoutVideo) 0L else branding.backgroundAudio.startTimeMs,
                                endTimeMs = if (branding.backgroundAudio.applyThroughoutVideo) duration else branding.backgroundAudio.endTimeMs,
                                sourceTrimStartMs = branding.backgroundAudio.trimStartMs,
                                sourceTrimEndMs = branding.backgroundAudio.trimEndMs,
                                loopToFillDuration = branding.backgroundAudio.loopEnabled,
                                applyThroughoutVideo = branding.backgroundAudio.applyThroughoutVideo,
                                volume = branding.backgroundAudio.volume,
                            ),
                        )
                    } else emptyList(),
                )
                else -> track
            }
        }
        return project.copy(brandingConfig = branding, tracks = syncedTracks)
    }

    private fun syncClipBackToBranding(
        branding: NewsBrandingConfig,
        clip: TimelineClip,
    ): NewsBrandingConfig {
        return when (clip.trackType) {
            TrackType.BACKGROUND -> branding.copy(
                background = branding.background.copy(
                    applyThroughoutVideo = clip.applyThroughoutVideo,
                    loopEnabled = clip.loopToFillDuration,
                    startTimeMs = clip.startTimeMs,
                    endTimeMs = clip.endTimeMs,
                ),
            )
            TrackType.HEADER -> branding.copy(
                header = branding.header.copy(
                    applyThroughoutVideo = clip.applyThroughoutVideo,
                    startTimeMs = clip.startTimeMs,
                    endTimeMs = clip.endTimeMs,
                ),
            )
            TrackType.FOOTER -> branding.copy(
                footer = branding.footer.copy(
                    applyThroughoutVideo = clip.applyThroughoutVideo,
                    persistentDisplay = clip.applyThroughoutVideo || branding.footer.persistentDisplay,
                    startTimeMs = clip.startTimeMs,
                    endTimeMs = clip.endTimeMs,
                ),
            )
            TrackType.BACKGROUND_SOUND -> branding.copy(
                backgroundAudio = branding.backgroundAudio.copy(
                    applyThroughoutVideo = clip.applyThroughoutVideo,
                    loopEnabled = clip.loopToFillDuration,
                    startTimeMs = clip.startTimeMs,
                    endTimeMs = clip.endTimeMs,
                ),
            )
            else -> branding
        }
    }
}
