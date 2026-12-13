# HMORIX EDITOR — PROJECT CHECKLIST

> **Single Source of Development Progress (Post Critical Repair Phase 1)**
> Status tags:
> - **Implemented in source (uncompiled)** — Code is written/repaired in Kotlin/Compose, pending Gradle build & device testing.
> - **Partially implemented** — Core logic/UI exists, with remaining P1/P2 items noted.
> - **Placeholder** — Uses stub URIs or status-only hook without backing audio/shader processing.
> - **Requires device testing** — Needs physical/emulator execution (Android 9 API 28+ & Media3 codecs).

## Phase 0 — Repository, Gradle & Documentation Setup
- [ ] **Partially implemented** — Root Gradle config (`settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`): all 11 Gradle projects (`:app` + 10 library modules) verified in `settings.gradle.kts`, plugin/dependency/SDK (`minSdk = 28`, `compileSdk = 35`, Java 17) consistency verified, and Android Studio import instructions added to `README.md`; **remaining:** `gradle/wrapper/gradle-wrapper.jar` is missing (no local Gradle/JDK installed) and must be generated on the build host via `gradle wrapper --gradle-version 8.10.2`.
- [x] **Implemented in source (uncompiled)** — Core Markdown documentation (`README.md`, `docs/FEATURE_SPECIFICATION.md`, `docs/ARCHITECTURE.md`, `docs/MODULE_INDEX.md`, `docs/AI_HANDOFF.md`, `docs/ERROR_LOG.md`, `docs/KNOWN_LIMITATIONS.md`).
- [x] **Implemented in source (uncompiled)** — Preserve existing workspace files (`news_graphics_editor_v2.html`, `IMG_20261210_233300.jpg`, `IMG_20261210_233319.jpg`, `VN20261210_235802.mp4`, `news.zip`).

## Phase 1 — Core Foundation (`:core:model`, `:core:designsystem`, `:core:data`)
- [x] **Implemented in source (uncompiled)** — `:core:model` domain models (`NewsProject` including persisted `mainVideoVolume` & `voiceOverVolume`, `NewsBrandingConfig`, `NewsBrandingPreset`, `TimelineTrack`, `TimelineClip`, `BroadcastOverlays`, `PresenterConfig`, `BackgroundReplacementConfig`, `ExportConfig`, `ExportState`).
- [x] **Implemented in source (uncompiled)** — `:core:designsystem` (`HmorixTheme`, `HmorixColors`, `EditorComponents.kt`).
- [x] **Implemented in source (uncompiled)** — `:core:data` atomic JSON persistence (`ProjectRepository`, `BrandingPresetRepository`, `AtomicJsonStore`) with debounced saves in `EditorViewModel`. (`Requires device testing`)
- [ ] **Partially implemented** — `:core:data` `BuiltInStudioCatalog`: studio background presets work in Compose & Bitmap export, **P1 remaining:** `studioAudioBeds` still have `assetUri = null` and lack bundled audio files.
- [x] **Implemented in source (uncompiled)** — `:core:data` `PersistableUriHelper` (`Requires device testing` across Android 9 SAF providers).

## Phase 2 — Project Creation, Media Import & Reusable News Branding
- [x] **Implemented in source (uncompiled)** — `:feature:projects` (`ProjectsScreen`, `ProjectsViewModel`). (`Requires device testing`)
- [ ] **Partially implemented** — `:feature:media` (`MediaImporter`, `MediaLibraryPanel`): **P1 remaining:** imported `MediaType.AUDIO` items need an assign action button in `MediaLibraryPanel`.
- [ ] **Partially implemented** — `:feature:branding` (`BrandingPanel`, `BrandingStateReducer`):
  - **News Background:** Independent controls implemented; **P1/P2 remaining:** looping background video behind PiP presenter is not yet composited.
  - **Heading Image / Header & Footer Image:** Independent controls, center-anchor coordinate parity (`CenteredNormalizedImageOverlay`), and Media3 `TimedBitmapOverlay` active windows implemented in source (uncompiled).
  - **Looping Background Sound:** User-picked audio controls + cumulative export `FadeAndLoopAudioProcessor` implemented in source (uncompiled); **P1 remaining:** built-in `studioAudioBeds` lack audio files.
  - **News Branding Presets:** Implemented in source (uncompiled).

## Phase 3 — Timeline, Audio & Broadcast Overlays
- [ ] **Partially implemented** — `:feature:timeline` (`TimelinePanel`, `TimelineStateReducer`): **P1/P2 remaining:** sync `upsertClip`/`deleteClip` back to `brandingConfig`/`totalDurationMs`, adjust `sourceTrimStartMs`/`sourceTrimEndMs`, and render `TransitionType` animations.
- [ ] **Partially implemented** — `:feature:audio`:
  - `VoiceOverRecorder` (`Implemented in source (uncompiled)`, `Requires device testing` on Android 9).
  - Audio mixer state flow (`mainVideoVolume`, `voiceOverVolume`) fixed in `EditorViewModel`, persisted in `NewsProject`, and wired into `NewsVideoExportEngine` (`Implemented in source (uncompiled)`).
  - **P1 remaining:** `AudioStudioPanel` SFX triggers still use `"hmorix://sfx/..."` placeholder URIs.

## Phase 4 — Editor Workspace, Preview, Presenter Mode & Export
- [ ] **Partially implemented** — `:feature:editor` (`EditorScreen`, `EditorViewModel`, `BroadcastPreviewCanvas`, `OverlaysAndScriptPanel`):
  - Center-anchored preview overlays and `MAIN_VIDEO` mute handling fixed (`Implemented in source (uncompiled)`).
  - **P1 remaining:** Timeline scrubbing does not call `videoPlayer.seekTo(playheadMs)`; `VOICE_OVER` and `SFX` preview playback not yet wired; presenter PiP/split and video `MediaOverlayItem`s not yet composited in export.
- [ ] **Placeholder** — `:feature:editor` Background Replacement (`DefaultBackgroundSegmenter`): **P2 remaining:** chroma-key shader / ML segmentation integration.
- [x] **Implemented in source (uncompiled)** — `:feature:export` Phase 1 P0 fixes (`NewsVideoExportEngine`, `FadeAndLoopAudioProcessor`, `OverlayBitmapRenderer`, `ExportScreen`):
  - Android 9 (API 28) `Environment.DIRECTORY_MOVIES` + `MediaScannerConnection` publishing + `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) runtime request, alongside Android 10+ `MediaStore`.
  - Media3 image `setFrameRate(fps)`, looping video `ClippingConfiguration`, `Presentation` on all clips, `Composition`-level `OverlayEffect` across all clips/loops, `DynamicBroadcastGraphicsOverlay` (timed subtitles, lower third, headline, animated ticker), `inSampleSize` bitmap loading, and cumulative `FadeAndLoopAudioProcessor`. (`Requires device testing`)

## Phase 5 — App Integration & Verification
- [x] **Implemented in source (uncompiled)** — `:app` (`HmorixApplication`, `MainActivity`, `HmorixNavHost`, `AndroidManifest.xml` with API 28 `WRITE_EXTERNAL_STORAGE`).
- [ ] **Requires device testing** — Generate `gradle-wrapper.jar`, run Gradle build, unit tests, and Android 9+ Media3 export verification (deferred until build/test is requested).
