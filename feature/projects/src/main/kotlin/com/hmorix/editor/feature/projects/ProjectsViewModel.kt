package com.hmorix.editor.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hmorix.editor.core.data.BrandingPresetRepository
import com.hmorix.editor.core.data.ProjectRepository
import com.hmorix.editor.core.model.AspectRatio
import com.hmorix.editor.core.model.NewsBrandingPreset
import com.hmorix.editor.core.model.NewsProject
import com.hmorix.editor.core.model.NewsTemplate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProjectsUiState(
    val projects: List<NewsProject> = emptyList(),
    val presets: List<NewsBrandingPreset> = emptyList(),
)

/** Manages the project dashboard list, template initialization, duplication, and deletion. */
class ProjectsViewModel(
    private val projectRepository: ProjectRepository,
    private val presetRepository: BrandingPresetRepository,
) : ViewModel() {

    val uiState: StateFlow<ProjectsUiState> = combine(
        projectRepository.projects,
        presetRepository.presets,
    ) { projects, presets ->
        ProjectsUiState(projects = projects, presets = presets)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProjectsUiState())

    init {
        viewModelScope.launch {
            projectRepository.loadAll()
            presetRepository.loadAll()
        }
    }

    fun createProject(
        title: String,
        aspectRatio: AspectRatio,
        template: NewsTemplate,
        initialPreset: NewsBrandingPreset?,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val created = projectRepository.createProject(title, aspectRatio, template, initialPreset)
            onCreated(created.id)
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch { projectRepository.duplicateProject(projectId) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { projectRepository.deleteProject(projectId) }
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val presetRepository: BrandingPresetRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectsViewModel(projectRepository, presetRepository) as T
        }
    }
}
