# HMORIX EDITOR

**HMORIX EDITOR** is a native Android news-video creation application built with **Kotlin**, **Jetpack Compose**, and **Android Media3**. It is designed to help creators and beginners produce broadcast-grade Instagram Reels (`9:16`), YouTube Shorts (`9:16`), and standard news videos (`16:9`) quickly using reusable news branding presets, multi-track timelines, overlays, voice-overs, and Media3 export pipelines.

## Key Capabilities

- **Project Management & News Templates:** Create, duplicate, open, and manage projects with built-in templates (*Breaking News*, *Studio Bulletin*, *Field Report*, *Reels Quick News*).
- **Reusable News Branding & Broadcast Layout System:**
  - Independent **News Background** (custom image/video/animated/studio preset with seamless looping).
  - Independent **Heading Image / Header** & **Footer Image** (PNG upload, resize, X/Y position, opacity, visibility, persistent display).
  - Independent **Looping Background Sound** (custom/default audio, volume, trim, fade-in/out, start/end timing, seamless looping).
  - **One-Tap News Branding Presets** (e.g., `HMORIX NEWS STANDARD`) with single-asset replacement.
- **Multi-Track Timeline Editor:** Touch-friendly tracks for Background, Video/Presenter, Overlays, Header, Footer, Text/Ticker/Lower Thirds, Voice-Over, and Background Sound, including **"Apply Throughout Video"**.
- **Broadcast Graphics:** Channel logo, headlines, lower thirds, animated scrolling news ticker, script & subtitles, and news transitions.
- **Voice-Over & Audio Mixing:** On-device voice-over recording, sound effects, background music, and multi-track mixing.
- **Presenter & Background Replacement:** Presenter PiP/layout controls plus a modular `BackgroundSegmenter` / chroma-key integration point for Media3 GL effects.
- **Media3 Export Pipeline:** Composites backgrounds, video clips, headers/footers, graphics, and mixed looping audio into MP4 saved to MediaStore.

## Documentation

- [Project Checklist](docs/PROJECT_CHECKLIST.md) — Single source of truth for implementation progress.
- [Feature Specification](docs/FEATURE_SPECIFICATION.md) — Complete functional and branding requirements.
- [Architecture](docs/ARCHITECTURE.md) — Multi-module Kotlin/Compose/Media3 architecture and rendering pipeline.
- [Module Index](docs/MODULE_INDEX.md) — Gradle modules, packages, and key source files.
- [AI Handoff](docs/AI_HANDOFF.md) — Development workflow, constraints, and continuation guidelines.
- [Error Log](docs/ERROR_LOG.md) — Known limitations, unresolved issues, and integration notes.
- [Known Limitations](docs/KNOWN_LIMITATIONS.md) — Engine, platform, and phase-deferred limitations.

## Android Studio Setup & First Build Instructions

### Prerequisites
- **Android Studio:** Ladybug (2024.2.1) or newer (supports AGP `8.7.3` & Kotlin `2.1.0`)
- **JDK:** Java 17 (bundled JetBrains Runtime in Android Studio works)
- **Android SDK:** Compile SDK `35` (Android 15), Build-Tools `35.0.0`, Minimum SDK `28` (Android 9)
- **Gradle:** `8.10.2` (configured in `gradle/wrapper/gradle-wrapper.properties`)

### Step 1 — Generate the Missing `gradle-wrapper.jar`
`gradle/wrapper/gradle-wrapper.jar` is not committed in this environment. Before running `./gradlew` from the CLI on your build machine, generate the Gradle `8.10.2` wrapper JAR:

```bash
cd /path/to/news
gradle wrapper --gradle-version 8.10.2
```

*(Alternatively, if you open the folder directly in Android Studio without `gradle-wrapper.jar`, configure **Settings -> Build, Execution, Deployment -> Build Tools -> Gradle -> Use Gradle from -> Specified location** or let Android Studio initialize the Gradle distribution, then run `gradle wrapper --gradle-version 8.10.2` from the terminal.)*

### Step 2 — Import into Android Studio
1. Open **Android Studio** and select **Open** (do not use *New Project*).
2. Select the repository root folder (`/root/news` or your cloned folder containing `settings.gradle.kts`).
3. Wait for **Gradle Sync** to resolve all 11 modules (`:app` + 10 core/feature library modules) and Android SDK 35 dependencies.
4. Select the `app` run configuration and deploy to an Android 9+ (API 28+) device or emulator.

## Preserved Workspace Assets

Existing sample media and legacy reference files in the root directory (`news_graphics_editor_v2.html`, `IMG_20261210_233300.jpg`, `IMG_20261210_233319.jpg`, `VN20261210_235802.mp4`, `news.zip`) are preserved unmodified.
