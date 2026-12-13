# HMORIX EDITOR — AI HANDOFF

## 1. Current State & Workflow Rules
- **Architecture:** 11-module (`:app` + 10 core/feature library modules) Kotlin + Jetpack Compose + Material 3 + Android Media3 (`1.5.1`) project in `/root/news`, targeting `minSdk = 28` (Android 9+), `compileSdk = 35`, Java 17.
- **Pre-Build Preparation Status:** Verified `settings.gradle.kts`, module dependencies, plugin declarations, `AndroidManifest.xml` permissions, and `README.md` Android Studio import steps. `gradle/wrapper/gradle-wrapper.jar` is missing (no local Gradle/JDK installed); run `gradle wrapper --gradle-version 8.10.2` on the build host before `./gradlew` CLI builds.
- **Phase 1 Status:** P0 critical repairs completed in source (uncompiled). See `docs/PROJECT_CHECKLIST.md`, `docs/ERROR_LOG.md`, and `docs/KNOWN_LIMITATIONS.md`.
- **Preserved Files:** Never modify `news_graphics_editor_v2.html`, `IMG_20261210_233300.jpg`, `IMG_20261210_233319.jpg`, `VN20261210_235802.mp4`, or `news.zip`.
- **Build Policy:** Do not execute Gradle builds, emulator runs, APK installs, or tests until explicitly requested.

## 2. Next Phase Tasks (Phase 2 — P1 / P2 Repairs)

1. **P1 — Built-In Studio Audio & SFX WAV Assets (`CRIT-007`):**
   - Bundle `res/raw` audio beds/SFX or implement an on-device PCM WAV synthesizer in `:core:data` so `BuiltInStudioCatalog.studioAudioBeds` and `AudioStudioPanel` SFX triggers resolve to playable `file://` / `android.resource://` URIs.
   - Add an assign button for `MediaType.AUDIO` items in `MediaLibraryPanel` (`NON-005`).
2. **P1 — Preview Playhead Sync & VO/SFX Playback (`CRIT-008`):**
   - Sync `videoPlayer.seekTo(playheadMs)` when scrubbing and synchronize `_playheadMs` with `videoPlayer.currentPosition` while playing.
   - Add preview `ExoPlayer` playback for `VOICE_OVER` (with `project.voiceOverVolume`) and `SFX` clips, plus `SFX` mixing in `NewsVideoExportEngine`.
3. **P1 — Dual-Video PiP Presenter & Timeline Sync (`CRIT-009-REM`, `NON-003`):**
   - Support multi-sequence `VideoCompositorSettings` in `NewsVideoExportEngine` and a second preview `PlayerView` for `PresenterLayoutMode` PiP/split over a looping video background and video `MediaOverlayItem`s.
   - Sync `TimelineStateReducer.upsertClip` / `deleteClip` back to `brandingConfig` and `totalDurationMs`, and adjust `sourceTrimStartMs`/`sourceTrimEndMs` when trimming.
4. **P2 — Transitions & Background Replacement Shaders (`LIM-P2-001`):**
   - Implement `TransitionType` GL effects and wire a chroma-key `GlEffect` / ML Kit `BackgroundSegmenter` implementation.
