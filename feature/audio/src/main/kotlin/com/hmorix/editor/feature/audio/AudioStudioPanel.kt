package com.hmorix.editor.feature.audio

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.LabeledSliderRow
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.LoopingAudioLayer
import com.hmorix.editor.core.model.MediaAsset
import com.hmorix.editor.core.model.MediaType
import kotlinx.coroutines.delay
import java.util.UUID

/** Voice-Over recorder, news sound effects, and background music mix controls. */
@Composable
fun AudioStudioPanel(
    backgroundAudio: LoopingAudioLayer,
    mainVideoVolume: Float,
    voiceOverVolume: Float,
    onMainVideoVolumeChange: (Float) -> Unit,
    onVoiceOverVolumeChange: (Float) -> Unit,
    onBackgroundAudioVolumeChange: (Float) -> Unit,
    onVoiceOverRecorded: (MediaAsset) -> Unit,
    onAddSoundEffect: (MediaAsset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val recorder = remember { VoiceOverRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            recorder.startRecording()
                .onSuccess {
                    isRecording = true
                    elapsedMs = 0L
                    errorMessage = null
                }
                .onFailure { errorMessage = it.localizedMessage }
        } else {
            errorMessage = "Microphone permission is required to record voice-over."
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(100L)
            elapsedMs += 100L
        }
    }

    DisposableEffect(Unit) {
        onDispose { recorder.stopSilently() }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            EditorSectionCard(title = "Voice-Over Recorder") {
                Text(
                    text = if (isRecording) "Recording: ${formatDurationMs(elapsedMs)}" else "Record narration directly onto the Voice-Over track",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isRecording) HmorixColors.BroadcastRed else HmorixColors.TextSecondary,
                )
                if (errorMessage != null) {
                    Text(errorMessage.orEmpty(), style = MaterialTheme.typography.labelMedium, color = HmorixColors.BroadcastRed)
                }
                Button(
                    onClick = {
                        if (isRecording) {
                            isRecording = false
                            recorder.stopRecording()?.let(onVoiceOverRecorded)
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                recorder.startRecording()
                                    .onSuccess {
                                        isRecording = true
                                        elapsedMs = 0L
                                        errorMessage = null
                                    }
                                    .onFailure { errorMessage = it.localizedMessage }
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) HmorixColors.SurfaceHighlight else HmorixColors.BroadcastRed,
                    ),
                ) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                    Text(if (isRecording) " Stop & Add to Timeline" else " Start Voice-Over")
                }
            }
        }

        item {
            EditorSectionCard(title = "News Sound Effects") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Breaking Stinger" to 1_500L,
                        "News Whoosh" to 900L,
                        "Studio Chime" to 1_200L,
                    ).forEach { (name, duration) ->
                        Button(
                            onClick = {
                                onAddSoundEffect(
                                    MediaAsset(
                                        id = UUID.randomUUID().toString(),
                                        displayName = name,
                                        uriString = "hmorix://sfx/${name.lowercase().replace(' ', '_')}",
                                        type = MediaType.AUDIO,
                                        durationMs = duration,
                                        isBuiltIn = true,
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.SurfaceHighlight),
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null)
                            Text(" $name", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            EditorSectionCard(title = "Audio Mixer Levels") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabeledSliderRow(
                        label = "Reporter / Video Audio",
                        value = mainVideoVolume,
                        valueRange = 0f..1f,
                        valueLabel = "${(mainVideoVolume * 100).toInt()}%",
                        onValueChange = onMainVideoVolumeChange,
                    )
                    LabeledSliderRow(
                        label = "Voice-Over Level",
                        value = voiceOverVolume,
                        valueRange = 0f..1f,
                        valueLabel = "${(voiceOverVolume * 100).toInt()}%",
                        onValueChange = onVoiceOverVolumeChange,
                    )
                    LabeledSliderRow(
                        label = "Looping BG Sound (${backgroundAudio.displayName})",
                        value = backgroundAudio.volume,
                        valueRange = 0f..1f,
                        valueLabel = "${(backgroundAudio.volume * 100).toInt()}%",
                        onValueChange = onBackgroundAudioVolumeChange,
                    )
                }
            }
        }
    }
}
