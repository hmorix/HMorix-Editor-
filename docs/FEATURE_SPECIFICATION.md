# HMORIX EDITOR — FEATURE SPECIFICATION

## 1. Product Goal
HMORIX EDITOR is a native Android news-video creation application tailored for Instagram Reels (`9:16`), YouTube Shorts (`9:16`), and standard news videos (`16:9`). Beginners can select a saved News Branding Preset, upload a reporter video, add a script/voice-over, and export a complete news broadcast video.

## 2. Core News Editor Capabilities

### 2.1 Project Creation & Management
- Create new projects with title, target aspect ratio (`9:16` Reels/Shorts or `16:9` Landscape), news template (*Breaking News*, *Studio Bulletin*, *Field Report*, *Reels Quick News*), and optional initial **News Branding Preset**.
- List, open, duplicate, and delete saved projects stored locally.

### 2.2 Media Import
- Import user videos, photos, PNG graphics (header, footer, channel logo), and audio files via Android system pickers (`OpenDocument` / Photo Picker) with persistent URI read permissions.
- Extract duration, resolution, and MIME metadata via `MediaMetadataRetriever`.
- Provide built-in default news studio backgrounds and default news background audio tracks.

### 2.3 Video Preview & Live Broadcast Compositor
- Live Media3 `ExoPlayer` playback synchronized with the timeline playhead.
- Real-time WYSIWYG overlay rendering for background, presenter/main video, header PNG, footer PNG, channel logo, headlines, lower thirds, animated scrolling news ticker, image/video overlays, and script subtitles.

### 2.4 Timeline Editing
- Touch-friendly multi-track timeline with dedicated tracks for:
  1. Background
  2. Main Video / Presenter
  3. Media Overlays (Image / PiP Video)
  4. Heading Image / Header
  5. Footer Image
  6. Broadcast Graphics (Headline, Lower Third, News Ticker, Subtitles)
  7. Voice-Over
  8. Background Sound & SFX
- Trim start/end, split at playhead, move/reorder, adjust duration/timing, delete clips, and toggle **"Apply Throughout Video"**.

### 2.5 Overlays, Channel Branding & Broadcast Text
- **Channel Logo:** Upload PNG, position, scale, opacity, visibility.
- **Headlines:** Breaking news banner text, accent color, font scale, timing.
- **Lower Thirds:** Reporter/subject name + role/location bar with timing.
- **Scrolling News Ticker:** Continuous horizontal scrolling headline strip with configurable speed, background color, and text color.
- **Script & Subtitles:** Teleprompter/script text editor with timed subtitle cues displayed on preview and burned into export.

### 2.6 Presenter Mode & Background Replacement
- Presenter positioning/scale (Full screen, Picture-in-Picture corner, Split studio frame).
- Background replacement mode selector (*Original*, *Chroma Key Green/Blue*, *Studio Blur/Backdrop*) backed by a modular `BackgroundSegmenter` interface for ML/GL segmentation plugins.

### 2.7 Voice-Over & Sound Editing
- Record voice-over directly in the editor using Android `MediaRecorder` (AAC/M4A).
- Add sound effects (news stingers/whooshes) and adjust independent track volumes and mutes.

### 2.8 News Transitions
- Configurable clip transitions: `CUT`, `CROSSFADE`, `WIPE_LEFT`, `NEWS_STINGER_FLASH`, `SLIDE_UP`.

---

## 3. Reusable News Background, Header, Footer & Looping Audio System

### 3.1 News Background
- Sources: uploaded image, uploaded video, animated studio background, or built-in studio preset.
- Supports continuous looping; when a background video reaches the end, it restarts automatically without visible interruption.

### 3.2 Heading Image / Header
- Independent upload section for PNG or other supported image formats containing channel headers or top news graphics.
- Controls: upload image, resize, X/Y position, opacity, visibility, enable/disable, and save as part of a reusable preset.
- Remains independently editable at all times.

### 3.3 Footer Image
- Independent upload section for PNG or supported images containing channel footers, bottom bars, or decorative lines.
- Controls: upload image, resize, X/Y position, opacity, visibility, enable/disable, persistent display throughout video, and save as part of a reusable preset.

### 3.4 Looping Background Sound
- Dedicated section for uploaded audio or built-in news background sounds.
- Controls: volume, trim start/end, fade-in/fade-out duration, loop enable/disable, and timeline start/end timing.
- When looping is enabled, audio repeats smoothly across the active range without gaps or clicks.

### 3.5 Independent Control System
- Background, Heading image, Footer image, and Background sound each have independent state, enable/disable toggles, and edit panels. Changing one element never mutates the others.

### 3.6 Timeline Integration & "Apply Throughout Video"
- Separate timeline tracks for Background, Heading image, Footer image, and Background sound.
- **"Apply Throughout Video"** toggle binds the element's end time to the project duration and repeats looping video/audio until the configured end time.

### 3.7 News Branding Presets
- Save all four elements (Background, Header, Footer, Background Sound + looping/layout settings) together as a named preset (e.g., `HMORIX NEWS STANDARD`).
- Support multiple presets, one-tap application to new or existing projects, and replacing any single asset without resetting the rest of the preset.

### 3.8 Video Export Parity
- Export screen renders via Media3 `Transformer`:
  - Composites active looping background.
  - Composites heading and footer images at configured normalized position, scale, opacity, and visibility window.
  - Renders channel logo, headlines, lower thirds, ticker, and subtitles.
  - Mixes looping background sound (with trim, volume, fade-in/out, and start/end timing) alongside voice-over, main video audio, and SFX.
  - Saves final MP4 to device storage (`Movies/HmorixEditor`).
