package com.hmorix.editor

import android.app.Application
import com.hmorix.editor.core.data.BrandingPresetRepository
import com.hmorix.editor.core.data.ProjectRepository

/** Application container providing shared repositories without external DI overhead. */
class HmorixApplication : Application() {

    lateinit var projectRepository: ProjectRepository
        private set

    lateinit var presetRepository: BrandingPresetRepository
        private set

    override fun onCreate() {
        super.onCreate()
        projectRepository = ProjectRepository(this)
        presetRepository = BrandingPresetRepository(this)
    }
}
