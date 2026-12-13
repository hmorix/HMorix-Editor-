# HMORIX EDITOR — ERROR LOG (POST CRITICAL REPAIR PHASE 1)

## Repaired in Phase 1 (Source-Verified Only — Pending Compilation & Device Test)

| ID | Module / File | Repair Applied |
| :--- | :--- | :--- |
| `CRIT-001` *(Partial)* | All 10 Android `build.gradle.kts`, `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties` | Updated `minSdk` from `26` to `28` across all 10 Android modules and added Gradle `8.10.2` wrapper scripts/properties. (`gradle/wrapper/gradle-wrapper.jar` still requires generation on a machine with Gradle/JDK.) |
| `CRIT-002` | `AndroidManifest.xml`, `ExportScreen.kt`, `feature/export/build.gradle.kts`, `NewsVideoExportEngine.kt` | Added `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`), runtime API 28 permission prompt, and `Environment.DIRECTORY_MOVIES` + `MediaScannerConnection.scanFile()` publishing for API 28 while preserving Android 10+ `MediaStore`. |
| `CRIT-003` | `NewsVideoExportEngine.kt` | Added `.setFrameRate(targetFps)` on image `EditedMediaItem`s, removed invalid `setDurationUs()` on video items, and implemented `MediaMetadataRetriever` loop repetition with `ClippingConfiguration`. |
| `CRIT-004` | `NewsVideoExportEngine.kt` | Moved `OverlayEffect` to `Composition.Builder(...).setEffects(...)` and applied `Presentation` to every clip/loop so overlays render across all clips and loops. |
| `CRIT-005` | `FadeAndLoopAudioProcessor.kt`, `NewsVideoExportEngine.kt` | Added `segmentStartMs` to `FadeAndLoopAudioProcessor` (`globalFrame = segmentStartFrames + processedFrames`) and created a per-segment processor instance so fade-in/fade-out span the full track rather than restarting per loop. |
| `CRIT-006` | `NewsProject.kt`, `EditorViewModel.kt`, `NewsVideoExportEngine.kt`, `BroadcastPreviewCanvas.kt` | Persisted `mainVideoVolume` and `voiceOverVolume` on `NewsProject`, read them directly inside `EditorViewModel.combine(...)`, and wired both + mute state into Media3 export. |
| `CRIT-009` *(Partial)* | `OverlayBitmapRenderer.kt`, `NewsVideoExportEngine.kt`, `BroadcastPreviewCanvas.kt` | Added `TimedBitmapOverlay` (Header/Footer/Logo/Image `MediaOverlayItem` windows), `DynamicBroadcastGraphicsOverlay` (timed subtitles, lower third, headline, scrolling ticker), `BackgroundScaleMode.FIT_CONTAIN`, `DefaultEncoderFactory` bitrate, and `CenteredNormalizedImageOverlay` center-anchor parity in preview. |
| `NON-001`, `NON-002`, `NON-004`, `NON-006` | `OverlayBitmapRenderer.kt`, `BroadcastPreviewCanvas.kt`, `EditorViewModel.kt`, `NewsVideoExportEngine.kt` | Added `inSampleSize` image subsampling, `onSizeChanged` center-anchoring, 250ms debounced `saveProject`, and cache MP4 cleanup after publish/error. |

## Remaining Open Issues (Deferred to Phase 2: P1 / P2)

| ID | Priority | Module / File | Description |
| :--- | :--- | :--- | :--- |
| `OPEN-001` | `P0 Build` | `gradle/wrapper/gradle-wrapper.jar` | Binary `gradle-wrapper.jar` is absent in `/root/news` (no local Gradle/JDK installed); run `gradle wrapper` or sync in Android Studio before running `./gradlew`. |
| `CRIT-007` | `P1` | `BuiltInStudioCatalog.kt`, `AudioStudioPanel.kt` | Built-in `studioAudioBeds` (`assetUri = null`) and SFX buttons (`"hmorix://sfx/..."`) lack bundled audio files or WAV synthesis. |
| `CRIT-008` | `P1` | `BroadcastPreviewCanvas.kt` | Timeline scrub does not call `videoPlayer.seekTo(playheadMs)`, playback timer is independent of `ExoPlayer`, and `VOICE_OVER`/`SFX` tracks do not play in preview. |
| `CRIT-009-REM` | `P1` | `NewsVideoExportEngine.kt`, `BroadcastPreviewCanvas.kt` | Video `MediaOverlayItem`s (`isVideo == true`), `PresenterLayoutMode` PiP/split, and background video behind PiP presenter are not yet composited in export/dual-player preview. |
| `NON-003` | `P1` | `TimelineStateReducer.kt` | `upsertClip`/`deleteClip` do not sync back to `brandingConfig`/`totalDurationMs`; timeline trim does not adjust `sourceTrimStartMs`/`sourceTrimEndMs`. |
| `NON-005` | `P1` | `MediaLibraryPanel.kt` | Imported `MediaType.AUDIO` assets have no assign button. |
| `LIM-P2-001` | `P2` | `BackgroundSegmenter.kt`, `TimelinePanel.kt` | Animated `TransitionType` effects and `BackgroundSegmenter` chroma-key/ML `GlEffect` shaders remain modular integration points. |
