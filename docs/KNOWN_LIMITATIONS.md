# HMORIX EDITOR — KNOWN LIMITATIONS

This document records remaining architectural, engine, and platform limitations after **Critical Repair Phase 1**.

## 1. Build & Runtime Verification Status
- **Uncompiled / Untested:** Per project rules, no Gradle sync, Kotlin compilation, unit tests, or Android 9+ device runs have been executed. All Phase 1 fixes are verified by source inspection only.
- **Gradle Wrapper JAR:** `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.properties` (`gradle-8.10.2`) are present, but `gradle/wrapper/gradle-wrapper.jar` must be populated on a build host (`gradle wrapper` or Android Studio sync).

## 2. Remaining Media3 Preview & Export Limitations (Deferred to Phase 2)
- **Dual Simultaneous Video Layers (`Background Video` + `Presenter Video`):** Preview uses one video `ExoPlayer` (`mainClipUri ?: bgVideoUri`), and export uses one visual `EditedMediaItemSequence`. Video `MediaOverlayItem`s (`isVideo == true`), `PresenterLayoutMode` PiP/split compositing, and looping background video behind a PiP presenter require a second preview `PlayerView` and multi-sequence `VideoCompositorSettings` in `NewsVideoExportEngine`.
- **Preview Playhead Seek & VO/SFX Preview (`P1`):** Timeline scrubbing does not seek `ExoPlayer`, and `VOICE_OVER` / `SFX` tracks are not yet played in preview (though `VOICE_OVER` IS mixed in export).
- **Animated Transitions (`P2`):** `TransitionType` (`CROSSFADE`, `WIPE_LEFT`, `NEWS_STINGER_FLASH`, `SLIDE_UP`) is stored in `TimelineClip` but renders as hard cuts until transition `GlEffect`s are wired.
- **Background Replacement / AI Person Segmentation (`P2`):** `BackgroundSegmenter` (`DefaultBackgroundSegmenter`) remains a modular interface awaiting chroma-key GL shaders or ML Kit Selfie Segmentation.

## 3. Built-In Media Assets (Deferred to Phase 2 / P1)
- **Default Studio Audio & SFX:** `BuiltInStudioCatalog.studioAudioBeds` (`assetUri = null`) and `AudioStudioPanel` SFX triggers (`"hmorix://sfx/..."`) require bundled `res/raw` audio files or an on-device WAV generator to produce audible sound.

## 4. Android 9 (API 28) Notes
- `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`), runtime permission request in `ExportScreen`, `Environment.DIRECTORY_MOVIES` + `MediaScannerConnection.scanFile()` publishing, and `inSampleSize` bitmap subsampling are implemented in source and require verification on an Android 9 device/emulator.
