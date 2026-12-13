# HMORIX EDITOR — MODULE INDEX

| Module | Package | Responsibility | Implemented Files |
| :--- | :--- | :--- | :--- |
| `:app` | `com.hmorix.editor` | App entry, repository wiring, Compose navigation, Manifest | `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `HmorixApplication.kt`, `HmorixNavHost.kt`, `MainActivity.kt` |
| `:core:model` | `com.hmorix.editor.core.model` | Pure Kotlin domain models for projects, timeline, branding, overlays, audio, export | `NewsProject.kt`, `NewsBrandingModels.kt`, `TimelineModels.kt`, `OverlayModels.kt`, `AudioExportModels.kt` |
| `:core:designsystem` | `com.hmorix.editor.core.designsystem` | Dark broadcast theme, palette, typography, reusable slider/toggle/card UI | `Color.kt`, `Theme.kt`, `EditorComponents.kt` |
| `:core:data` | `com.hmorix.editor.core.data` | Atomic JSON persistence, built-in studio assets, default presets, URI helper | `AtomicJsonStore.kt`, `BuiltInStudioCatalog.kt`, `PersistableUriHelper.kt`, `ProjectRepository.kt`, `BrandingPresetRepository.kt` |
| `:feature:projects` | `com.hmorix.editor.feature.projects` | Project dashboard, project creation dialog, template & preset selection | `ProjectsScreen.kt`, `ProjectsViewModel.kt` |
| `:feature:media` | `com.hmorix.editor.feature.media` | Document/Photo picker importer, metadata extractor, studio media browser | `MediaImporter.kt`, `MediaLibraryPanel.kt` |
| `:feature:branding` | `com.hmorix.editor.feature.branding` | Independent Background, Header, Footer, Looping Sound controls & Preset manager | `BrandingStateReducer.kt`, `BrandingPanel.kt` |
| `:feature:timeline` | `com.hmorix.editor.feature.timeline` | Multi-track timeline UI, scrubbing, trim/split, "Apply Throughout Video", transitions | `TimelineStateReducer.kt`, `TimelinePanel.kt` |
| `:feature:audio` | `com.hmorix.editor.feature.audio` | Voice-over recorder (M4A), SFX triggers, mix level sliders | `VoiceOverRecorder.kt`, `AudioStudioPanel.kt` |
| `:feature:editor` | `com.hmorix.editor.feature.editor` | Editor screen, Media3 ExoPlayer preview, live overlay compositor, presenter & script tools | `EditorScreen.kt`, `EditorViewModel.kt`, `BroadcastPreviewCanvas.kt`, `OverlaysAndScriptPanel.kt`, `BackgroundSegmenter.kt` |
| `:feature:export` | `com.hmorix.editor.feature.export` | Media3 Transformer export pipeline, `FadeAndLoopAudioProcessor`, overlay renderer, Export UI | `NewsVideoExportEngine.kt`, `FadeAndLoopAudioProcessor.kt`, `OverlayBitmapRenderer.kt`, `ExportScreen.kt`, `ExportViewModel.kt` |
