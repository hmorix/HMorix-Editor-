package com.hmorix.editor.feature.timeline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.LabeledSliderRow
import com.hmorix.editor.core.designsystem.LabeledToggleRow
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.TimelineClip
import com.hmorix.editor.core.model.TimelineTrack
import com.hmorix.editor.core.model.TrackType
import com.hmorix.editor.core.model.TransitionSpec
import com.hmorix.editor.core.model.TransitionType

/**
 * Touch-friendly multi-track Compose timeline editor with dedicated lanes for
 * Background, Main Video, Overlays, Header, Footer, Graphics, Voice-Over, and BG Sound.
 */
@Composable
fun TimelinePanel(
    project: NewsProject,
    playheadMs: Long,
    onSeekMs: (Long) -> Unit,
    onUpdateClip: (TimelineClip) -> Unit,
    onSplitClip: (clipId: String) -> Unit,
    onDeleteClip: (clipId: String) -> Unit,
    onToggleApplyThroughout: (clipId: String) -> Unit,
    onUpdateTransition: (clipId: String, TransitionSpec) -> Unit,
    onToggleTrackMute: (trackId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var pxPerSecond by remember { mutableFloatStateOf(24f) }
    val scrollState = rememberScrollState()

    val selectedClip = project.tracks
        .flatMap { it.clips }
        .firstOrNull { it.id == selectedClipId }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Playhead: ${formatDurationMs(playheadMs)} / ${formatDurationMs(project.totalDurationMs)}",
                style = MaterialTheme.typography.titleSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { pxPerSecond = (pxPerSecond - 6f).coerceAtLeast(12f) }) { Text("Zoom -") }
                TextButton(onClick = { pxPerSecond = (pxPerSecond + 6f).coerceAtMost(64f) }) { Text("Zoom +") }
            }
        }

        Slider(
            value = playheadMs.toFloat(),
            onValueChange = { onSeekMs(it.toLong()) },
            valueRange = 0f..project.totalDurationMs.coerceAtLeast(1_000L).toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = HmorixColors.BroadcastRed,
                activeTrackColor = HmorixColors.BroadcastRed,
            ),
        )

        val totalWidthDp: Dp = ((project.totalDurationMs / 1000f) * pxPerSecond).coerceAtLeast(320f).dp

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(project.tracks, key = { it.id }) { track ->
                TimelineTrackRow(
                    track = track,
                    totalWidthDp = totalWidthDp,
                    pxPerSecond = pxPerSecond,
                    playheadMs = playheadMs,
                    selectedClipId = selectedClipId,
                    scrollState = scrollState,
                    onSelectClip = { selectedClipId = it.id },
                    onToggleMute = { onToggleTrackMute(track.id) },
                )
            }
        }

        if (selectedClip != null) {
            SelectedClipInspector(
                clip = selectedClip,
                projectDurationMs = project.totalDurationMs,
                onUpdateClip = onUpdateClip,
                onSplit = { onSplitClip(selectedClip.id) },
                onDelete = {
                    onDeleteClip(selectedClip.id)
                    selectedClipId = null
                },
                onToggleApplyThroughout = { onToggleApplyThroughout(selectedClip.id) },
                onUpdateTransition = { onUpdateTransition(selectedClip.id, it) },
            )
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: TimelineTrack,
    totalWidthDp: Dp,
    pxPerSecond: Float,
    playheadMs: Long,
    selectedClipId: String?,
    scrollState: androidx.compose.foundation.ScrollState,
    onSelectClip: (TimelineClip) -> Unit,
    onToggleMute: () -> Unit,
) {
    val trackColor = when (track.type) {
        TrackType.BACKGROUND -> Color(0xFF1D3557)
        TrackType.MAIN_VIDEO -> HmorixColors.BroadcastRed.copy(alpha = 0.78f)
        TrackType.MEDIA_OVERLAY -> HmorixColors.BroadcastBlue.copy(alpha = 0.78f)
        TrackType.HEADER, TrackType.FOOTER -> Color(0xFF6A4C93)
        TrackType.BROADCAST_GRAPHICS -> HmorixColors.BroadcastAmber.copy(alpha = 0.78f)
        TrackType.VOICE_OVER -> HmorixColors.BroadcastTeal.copy(alpha = 0.8f)
        TrackType.BACKGROUND_SOUND, TrackType.SFX -> Color(0xFF2E7D32)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(HmorixColors.SurfaceElevated)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.width(108.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = track.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onToggleMute, modifier = Modifier.width(28.dp).height(28.dp)) {
                Icon(
                    imageVector = if (track.muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Mute ${track.label}",
                    tint = if (track.muted) HmorixColors.BroadcastRed else HmorixColors.TextSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .horizontalScroll(scrollState)
                .background(HmorixColors.Surface, RoundedCornerShape(6.dp)),
        ) {
            Box(modifier = Modifier.width(totalWidthDp).height(38.dp)) {
                track.clips.forEach { clip ->
                    val leftDp = ((clip.startTimeMs / 1000f) * pxPerSecond).dp
                    val widthDp = ((clip.durationMs / 1000f) * pxPerSecond).coerceAtLeast(36f).dp
                    val isSelected = clip.id == selectedClipId
                    Box(
                        modifier = Modifier
                            .offset(x = leftDp)
                            .width(widthDp)
                            .height(34.dp)
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(trackColor)
                            .border(
                                BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Color.White else HmorixColors.Border),
                                RoundedCornerShape(6.dp),
                            )
                            .clickable { onSelectClip(clip) }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        val badge = if (clip.applyThroughoutVideo) "∞ ${clip.label}" else clip.label
                        Text(text = badge, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                    }
                }

                // Vertical playhead marker
                val playheadDp = ((playheadMs / 1000f) * pxPerSecond).dp
                Box(
                    modifier = Modifier
                        .offset(x = playheadDp)
                        .width(2.dp)
                        .height(38.dp)
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun SelectedClipInspector(
    clip: TimelineClip,
    projectDurationMs: Long,
    onUpdateClip: (TimelineClip) -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onToggleApplyThroughout: () -> Unit,
    onUpdateTransition: (TransitionSpec) -> Unit,
) {
    EditorSectionCard(
        title = "Clip: ${clip.label}",
        trailing = {
            Row {
                IconButton(onClick = onSplit) {
                    Icon(Icons.Default.ContentCut, contentDescription = "Split at Playhead", tint = HmorixColors.TextPrimary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Clip", tint = HmorixColors.BroadcastRed)
                }
            }
        },
    ) {
        LabeledToggleRow(
            label = "Apply Throughout Video",
            subtitle = "Matches full duration & repeats looping media automatically",
            checked = clip.applyThroughoutVideo,
            onCheckedChange = { onToggleApplyThroughout() },
        )

        if (!clip.applyThroughoutVideo) {
            val maxMs = projectDurationMs.coerceAtLeast(1000L).toFloat()
            LabeledSliderRow(
                label = "Start Time",
                value = clip.startTimeMs.toFloat(),
                valueRange = 0f..(clip.endTimeMs - 200L).coerceAtLeast(0L).toFloat(),
                valueLabel = formatDurationMs(clip.startTimeMs),
                onValueChange = { onUpdateClip(clip.copy(startTimeMs = it.toLong())) },
            )
            LabeledSliderRow(
                label = "End Time",
                value = clip.endTimeMs.toFloat(),
                valueRange = (clip.startTimeMs + 200L).toFloat()..maxMs,
                valueLabel = formatDurationMs(clip.endTimeMs),
                onValueChange = { onUpdateClip(clip.copy(endTimeMs = it.toLong())) },
            )
        }

        if (clip.trackType == TrackType.MAIN_VIDEO) {
            Text("Outgoing Transition", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TransitionType.entries) { type ->
                    FilterChip(
                        selected = clip.transitionOut.type == type,
                        onClick = { onUpdateTransition(clip.transitionOut.copy(type = type)) },
                        label = { Text(type.displayName) },
                    )
                }
            }
        }
    }
}
