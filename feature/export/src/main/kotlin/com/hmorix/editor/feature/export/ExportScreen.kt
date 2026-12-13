package com.hmorix.editor.feature.export

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.hmorix.editor.core.designsystem.EditorSectionCard
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.ExportResolution
import com.hmorix.editor.core.model.ExportState

@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    onBack: () -> Unit,
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var storagePermissionDenied by remember { mutableStateOf(false) }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            storagePermissionDenied = false
            viewModel.startExport()
        } else {
            storagePermissionDenied = true
        }
    }

    val triggerExportWithPermissions: () -> Unit = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                storagePermissionDenied = false
                viewModel.startExport()
            } else {
                legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        } else {
            viewModel.startExport()
        }
    }

    Scaffold(
        containerColor = HmorixColors.Background,
        topBar = {
            TopAppBar(
                title = { Text("Export News Video") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = HmorixColors.Surface),
            )
        },
    ) { padding ->
        val activeProject = project
        if (activeProject == null) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text("Loading project...", style = MaterialTheme.typography.bodyMedium)
            }
            return@Scaffold
        }

        val cfg = activeProject.exportConfig
        val branding = activeProject.brandingConfig

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditorSectionCard(title = "Composition Summary") {
                Text("${activeProject.title} • ${activeProject.aspectRatio.label}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Duration: ${formatDurationMs(activeProject.totalDurationMs)} | " +
                        "Background: ${if (branding.background.enabled) branding.background.displayName else "Off"} | " +
                        "Header: ${if (branding.header.enabled && branding.header.visible) "On" else "Off"} | " +
                        "Footer: ${if (branding.footer.enabled && branding.footer.visible) "On" else "Off"} | " +
                        "BG Sound: ${if (branding.backgroundAudio.enabled) branding.backgroundAudio.displayName else "Off"}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            EditorSectionCard(title = "Output Settings") {
                OutlinedTextField(
                    value = cfg.outputFileName,
                    onValueChange = { name -> viewModel.updateExportConfig { it.copy(outputFileName = name) } },
                    label = { Text("Output File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Resolution", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = cfg.resolution == res,
                            onClick = { viewModel.updateExportConfig { it.copy(resolution = res) } },
                            label = { Text(res.label) },
                        )
                    }
                }
                Text("Frame Rate", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60).forEach { fps ->
                        FilterChip(
                            selected = cfg.fps == fps,
                            onClick = { viewModel.updateExportConfig { it.copy(fps = fps) } },
                            label = { Text("$fps FPS") },
                        )
                    }
                }
            }

            if (storagePermissionDenied) {
                Text(
                    text = "Storage permission is required on Android 9 to save exported videos into Movies/HmorixEditor.",
                    style = MaterialTheme.typography.labelMedium,
                    color = HmorixColors.BroadcastRed,
                )
            }

            when (val state = exportState) {
                ExportState.Idle, ExportState.Cancelled -> {
                    Button(
                        onClick = triggerExportWithPermissions,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                        Text(" Render & Save MP4")
                    }
                }
                is ExportState.Running -> {
                    EditorSectionCard(title = "Rendering via Media3 Transformer") {
                        Text("${state.stageLabel} (${state.progressPercent}%)", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = HmorixColors.BroadcastRed,
                        )
                        Button(
                            onClick = viewModel::cancelExport,
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.SurfaceHighlight),
                        ) {
                            Text("Cancel Export")
                        }
                    }
                }
                is ExportState.Completed -> {
                    EditorSectionCard(title = "Export Complete") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = HmorixColors.BroadcastTeal)
                            Column {
                                Text("Saved to Movies/HmorixEditor", style = MaterialTheme.typography.bodyMedium)
                                Text(state.outputUri, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Button(
                            onClick = triggerExportWithPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                        ) {
                            Text("Export Again")
                        }
                    }
                }
                is ExportState.Failed -> {
                    EditorSectionCard(title = "Export Error") {
                        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = HmorixColors.BroadcastRed)
                        Button(
                            onClick = triggerExportWithPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                        ) {
                            Text("Retry Export")
                        }
                    }
                }
            }
        }
    }
}
