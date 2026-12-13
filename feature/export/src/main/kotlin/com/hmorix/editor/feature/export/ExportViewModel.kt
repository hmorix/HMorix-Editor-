package com.hmorix.editor.feature.export

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.hmorix.editor.core.data.ProjectRepository
import com.hmorix.editor.core.model.ExportConfig
import com.hmorix.editor.core.model.ExportState
import com.hmorix.editor.core.model.NewsProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@UnstableApi
class ExportViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    context: Context,
) : ViewModel() {

    private val engine = NewsVideoExportEngine(context.applicationContext)

    private val _project = MutableStateFlow<NewsProject?>(null)
    val project: StateFlow<NewsProject?> = _project.asStateFlow()

    val exportState: StateFlow<ExportState> = engine.exportState

    init {
        viewModelScope.launch {
            _project.value = projectRepository.getById(projectId)
        }
    }

    fun updateExportConfig(update: (ExportConfig) -> ExportConfig) {
        val current = _project.value ?: return
        val updated = current.copy(exportConfig = update(current.exportConfig))
        _project.value = updated
        viewModelScope.launch { projectRepository.saveProject(updated) }
    }

    fun startExport() {
        val current = _project.value ?: return
        engine.startExport(current, viewModelScope)
    }

    fun cancelExport() {
        engine.cancelExport()
    }

    class Factory(
        private val projectId: String,
        private val projectRepository: ProjectRepository,
        private val context: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExportViewModel(projectId, projectRepository, context) as T
        }
    }
}
