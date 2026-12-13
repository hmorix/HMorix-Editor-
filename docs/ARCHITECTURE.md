# HMORIX EDITOR — ARCHITECTURE

## 1. Architectural Principles
- **Native Android Only:** 100% Kotlin + Jetpack Compose + Material 3 + Android Media3 (`ExoPlayer`, `Transformer`, `Effect`).
- **Modular Feature Separation:** Clean separation between domain models (`:core:model`), design system (`:core:designsystem`), persistence/repositories (`:core:data`), focused feature modules (`:feature:*`), and application wiring (`:app`).
- **Unidirectional Data Flow (UDF):** Each screen/editor feature exposes immutable `StateFlow` UI state and explicit user intents/actions. No placeholder/no-op controls.
- **Preview-to-Export Parity:** Both the Compose live preview and the Media3 `Transformer` export pipeline consume the exact same normalized coordinates (`0f..1f`), opacity, timing windows, and `NewsBrandingConfig`.

## 2. Module Dependency Graph

```text
                    :app
         ┌───────────┼───────────┐
         ▼           ▼           ▼
 :feature:projects  :feature:editor  :feature:export
                     │   │   │   │
        ┌────────────┘   │   │   └────────────┐
        ▼                ▼   ▼                ▼
:feature:media   :feature:branding   :feature:timeline   :feature:audio
        │                │                   │                │
        └────────────────┴─────────┬─────────┴────────────────┘
                                   ▼
                              :core:data
                         ┌─────────┴─────────┐
                         ▼                   ▼
                   :core:model       :core:designsystem
```

## 3. Reusable News Branding & Broadcast Layout Architecture

### 3.1 Independent Layer State (`NewsBrandingConfig`)
Inside `:core:model`, `NewsBrandingConfig` isolates the four branding pillars into distinct immutable data classes:
- `BackgroundLayer`: `enabled`, `sourceType` (`IMAGE`, `VIDEO`, `ANIMATED_PRESET`, `STUDIO_PRESET`), `assetUri`, `presetId`, `loopEnabled`, `applyThroughoutVideo`, `startTimeMs`, `endTimeMs`, `scaleMode`.
- `OverlayImageLayer` (used independently for `headerLayer` and `footerLayer`): `enabled`, `visible`, `assetUri`, `scale`, `normalizedX`, `normalizedY`, `opacity`, `persistentDisplay`, `applyThroughoutVideo`, `startTimeMs`, `endTimeMs`.
- `LoopingAudioLayer`: `enabled`, `assetUri`, `presetId`, `volume`, `trimStartMs`, `trimEndMs`, `fadeInMs`, `fadeOutMs`, `loopEnabled`, `applyThroughoutVideo`, `startTimeMs`, `endTimeMs`.

Because each layer is updated via pure copy reducers (`updateBackground`, `updateHeader`, `updateFooter`, `updateBackgroundAudio`), modifying one layer never affects the others.

### 3.2 News Branding Presets (`BrandingPresetRepository`)
- Presets (`NewsBrandingPreset`) serialize `NewsBrandingConfig` to JSON in `filesDir/hmorix_presets.json`.
- Includes a built-in default preset (`HMORIX NEWS STANDARD`).
- Applying a preset copies its configuration into the active `NewsProject.brandingConfig`; individual asset replacement updates only that specific layer URI/ID while keeping the remaining preset configuration intact.

## 4. Media3 Preview & Rendering Pipeline

### 4.1 Live Preview (`:feature:editor`)
- **Primary Video Playback:** `ExoPlayer` with `RepeatMode.ONE` or playlist looping for background video when previewing a looping background track, synchronized to project timeline clock.
- **Broadcast Graphics Preview:** Compose `BoxWithConstraints` overlay layer rendering normalized Header PNG, Footer PNG, Channel Logo, Headline, Lower Third, animated scrolling Ticker, and Script Subtitles at the exact normalized coordinates/alphas used by export.
- **Background Audio Preview:** Secondary `ExoPlayer` instance configured with `RepeatMode.ONE` and volume/trim clipping (`MediaItem.ClippingConfiguration`) for smooth looping audio preview.

### 4.2 Export Engine (`:feature:export`)
- Uses `androidx.media3.transformer.Transformer` + `Composition`:
  1. **Video Sequence (`EditedMediaItemSequence`):** Builds the main visual sequence (or looping background `EditedMediaItem` items repeated up to project duration when `applyThroughoutVideo` / `loopEnabled` is active).
  2. **Overlay Effects (`OverlayEffect`):** Converts active Header PNG, Footer PNG, Channel Logo, Headline, Lower Third, Ticker frame, and Subtitle overlays into `TextureOverlay` (`BitmapOverlay` / time-bounded overlays) positioned using Media3 normalized NDC/overlay coordinates and alpha.
  3. **Audio Mixing (`AudioMixer` + `FadeAndLoopAudioProcessor`):** Mixes main video audio, Voice-Over sequence, SFX, and looping background audio. A custom `BaseAudioProcessor` (`FadeAndLoopAudioProcessor`) enforces trim bounds, sample-accurate fade-in/fade-out gain ramps, and seamless loop boundaries without clicks.
  4. **Modular Integration Point for AI/GL Background Replacement:** `BackgroundSegmenter` interface in `:feature:editor` / `:feature:export` defines a pluggable `GlEffect` / `FrameProcessor` hook for ML Kit Selfie Segmentation or custom chroma-key shaders (currently ships with a documented chroma-key / studio-backdrop configuration and modular `GlEffect` provider hook).
