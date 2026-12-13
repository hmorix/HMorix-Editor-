HMORIX EDITOR — ANDROID PROJECT HANDOFF

You are taking over an existing native Android application called HMORIX EDITOR.

The project already exists in a GitHub repository and was initially developed using Antigravity CLI.

Your task is to understand the existing implementation, identify problems, and continue development without destroying or recreating the project.

1. Project identity

- App name: HMORIX EDITOR
- Platform: Native Android
- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Architecture: Modular Android project with MVVM
- Video engine: AndroidX Media3 ExoPlayer and Transformer
- Minimum Android version: Android 9 (API 28)
- Compile SDK: 35
- Java: 17
- Gradle: 8.10.2

This is a mobile news-video editing application inspired by professional video editors such as CapCut and VN.

It is intended for Instagram Reels, YouTube Shorts and news-channel video production.

2. Critical instructions

1. Do not recreate the project from scratch.
2. Do not replace Kotlin with Java, Flutter, React Native or a web application.
3. Preserve the existing modular architecture.
4. Do not delete existing working functionality.
5. Do not rewrite entire modules unnecessarily.
6. Do not remove existing files or user media.
7. Do not introduce paid APIs or mandatory subscriptions.
8. Do not claim a feature is implemented unless actual working code exists.
9. Maintain compatibility with Android 9 (API 28).
10. Keep documentation updated after every significant change.

3. Read these documents first

Read only these files initially:

- README.md
- docs/PROJECT_CHECKLIST.md
- docs/AI_HANDOFF.md
- docs/ARCHITECTURE.md
- docs/MODULE_INDEX.md
- docs/FEATURE_SPECIFICATION.md
- docs/KNOWN_LIMITATIONS.md
- docs/ERROR_LOG.md

Use these documents as the primary project reference.

Do not scan the entire repository repeatedly. Inspect relevant source files only when needed.

4. Existing project modules

The project includes:

- :app
- :core:model
- :core:designsystem
- :core:data
- :feature:projects
- :feature:media
- :feature:branding
- :feature:timeline
- :feature:audio
- :feature:editor
- :feature:export

Preserve these modules and their dependencies.

5. Existing application features

The project already contains source implementations for:

- Project creation, duplication and deletion.
- News video templates.
- Media import.
- Reusable news branding presets.
- Background, heading and footer image controls.
- Background sound configuration.
- Multi-track editing timeline.
- Video and presenter tracks.
- Voice-over recording.
- Audio mixer.
- Headlines, lower thirds, ticker and subtitles.
- Channel logo and broadcast graphics.
- ExoPlayer preview.
- Media3 Transformer export.
- Android 9 export publishing support.

These implementations have not all been compiled or tested. Inspect before modifying.

6. Development priorities

Follow the existing checklist.

Phase 1: Build readiness

- Resolve Gradle wrapper setup.
- Verify dependencies and plugin compatibility.
- Resolve Kotlin compilation errors.
- Resolve AndroidManifest and permission problems.
- Verify all 11 Gradle projects.

Phase 2: Editor functionality

- Synchronize preview playback with timeline position.
- Implement voice-over and SFX preview playback.
- Fix audio mixer behavior.
- Synchronize timeline and branding durations.
- Improve project autosave and recovery.
- Improve media memory management.

Phase 3: Advanced editing

- Implement chroma-key background removal.
- Add presenter picture-in-picture and split layouts.
- Implement animated transitions.
- Implement scrolling animated ticker.
- Improve overlay timing.
- Ensure preview and exported video match.

Phase 4: Export reliability

- Verify 9:16, 16:9 and 1:1 output.
- Verify audio mixing and synchronization.
- Verify header, footer, logo, subtitles and ticker.
- Verify Android 9 gallery publishing.
- Test export on actual devices.

7. UI requirements

Keep the interface beginner-friendly.

The main editor should provide:

- Video preview at the top.
- Timeline below the preview.
- Editing tools accessible through a bottom toolbar.
- Separate panels for media, audio, text, branding, background and transitions.
- Clear playback controls.
- Easy project saving and exporting.

Do not redesign the entire interface without first reviewing the current implementation.

8. Development workflow

Before modifying any code:

1. Understand the relevant existing module.
2. Identify the actual problem.
3. Inspect its dependencies and related files.
4. Explain the intended changes.
5. Implement the smallest reliable solution.
6. Update the checklist and error log.
7. Report what changed and what remains incomplete.

Do not make multiple unrelated architectural changes in one operation.

9. Testing and honesty

Use Android Studio and its build tools for compilation, Gradle sync, testing and APK generation.

If your environment cannot execute Android builds, clearly report that limitation.

Never report successful compilation, device compatibility or video export unless actually verified.

10. First task — Project assessment

Start by:

1. Confirming that the correct GitHub repository has been imported.
2. Reading the documentation listed above.
3. Checking the current Git branch and working-tree status.
4. Verifying the Gradle wrapper and build configuration.
5. Identifying whether the project is ready for its first Gradle sync.
6. Listing any missing files or configuration.
7. Preparing a prioritized first-build action plan.

Do not implement new features yet.

Do not recreate the application.

Stop after the assessment and present the report.

The goal is to continue the existing HMORIX EDITOR project, not start another project.
