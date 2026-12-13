package com.hmorix.editor.feature.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hmorix.editor.core.designsystem.HmorixColors
import com.hmorix.editor.core.designsystem.formatDurationMs
import com.hmorix.editor.core.model.AspectRatio
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.NewsTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    viewModel: ProjectsViewModel,
    onOpenProject: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = HmorixColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("HMORIX EDITOR", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "News Reels & Broadcast Studio",
                            style = MaterialTheme.typography.labelMedium,
                            color = HmorixColors.BroadcastRed,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = HmorixColors.Surface),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = HmorixColors.BroadcastRed,
                contentColor = HmorixColors.TextPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "New News Project")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                QuickStarterBanner(
                    presets = state.presets,
                    onQuickCreate = { template, preset ->
                        viewModel.createProject(
                            title = "${template.displayName} Reel",
                            aspectRatio = AspectRatio.REELS_9_16,
                            template = template,
                            initialPreset = preset,
                            onCreated = onOpenProject,
                        )
                    },
                )
            }

            item {
                Text(
                    text = "Your Projects (${state.projects.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (state.projects.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = HmorixColors.SurfaceElevated),
                        border = BorderStroke(1.dp, HmorixColors.Border),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.MovieCreation,
                                contentDescription = null,
                                tint = HmorixColors.BroadcastRed,
                            )
                            Text("No news projects yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap + to create a 9:16 Reel or YouTube Short with a saved News Branding Preset.",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
                            ) {
                                Text("Create First News Video")
                            }
                        }
                    }
                }
            } else {
                items(state.projects, key = { it.id }) { project ->
                    ProjectRowCard(
                        project = project,
                        onOpen = { onOpenProject(project.id) },
                        onDuplicate = { viewModel.duplicateProject(project.id) },
                        onDelete = { viewModel.deleteProject(project.id) },
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            presets = state.presets,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, ratio, template, preset ->
                showCreateDialog = false
                viewModel.createProject(title, ratio, template, preset, onOpenProject)
            },
        )
    }
}

@Composable
private fun QuickStarterBanner(
    presets: List<NewsBrandingPreset>,
    onQuickCreate: (NewsTemplate, NewsBrandingPreset?) -> Unit,
) {
    val defaultPreset = presets.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick News Templates", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(NewsTemplate.entries) { template ->
                Card(
                    modifier = Modifier
                        .width(196.dp)
                        .clickable { onQuickCreate(template, defaultPreset) },
                    colors = CardDefaults.cardColors(containerColor = HmorixColors.SurfaceElevated),
                    border = BorderStroke(1.dp, Color(template.accentHex).copy(alpha = 0.6f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(template.accentHex))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("9:16", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        Text(template.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(template.description, style = MaterialTheme.typography.labelMedium, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectRowCard(
    project: NewsProject,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = HmorixColors.SurfaceElevated),
        border = BorderStroke(1.dp, HmorixColors.Border),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(project.title, style = MaterialTheme.typography.titleMedium)
                val presetName = project.brandingConfig.activePresetName ?: "Custom Branding"
                Text(
                    text = "${project.aspectRatio.label} • ${project.template.displayName} • ${formatDurationMs(project.totalDurationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = "Preset: $presetName",
                    style = MaterialTheme.typography.labelMedium,
                    color = HmorixColors.BroadcastTeal,
                )
            }
            IconButton(onClick = onDuplicate) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", tint = HmorixColors.TextSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HmorixColors.BroadcastRed)
            }
        }
    }
}

@Composable
private fun CreateProjectDialog(
    presets: List<NewsBrandingPreset>,
    onDismiss: () -> Unit,
    onCreate: (String, AspectRatio, NewsTemplate, NewsBrandingPreset?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf(AspectRatio.REELS_9_16) }
    var template by remember { mutableStateOf(NewsTemplate.BREAKING_NEWS) }
    var selectedPreset by remember { mutableStateOf(presets.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HmorixColors.Surface,
        title = { Text("New News Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    placeholder = { Text("Evening Breaking Reel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Format", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AspectRatio.entries) { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { aspectRatio = ratio },
                            label = { Text(ratio.label) },
                        )
                    }
                }
                Text("Template", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(NewsTemplate.entries) { item ->
                        FilterChip(
                            selected = template == item,
                            onClick = { template = item },
                            label = { Text(item.displayName) },
                        )
                    }
                }
                Text("News Branding Preset", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = selectedPreset?.id == preset.id,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.name) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, aspectRatio, template, selectedPreset) },
                colors = ButtonDefaults.buttonColors(containerColor = HmorixColors.BroadcastRed),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
