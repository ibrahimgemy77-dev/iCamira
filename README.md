# iCamera 0.1 (core camera)

## Get the APK
1. Create a GitHub repository and upload the CONTENTS of this folder, including `.github`.
2. Open Actions > Build APK > Run workflow.
3. Download the `iCamera-debug` artifact and unzip it.
4. On the phone, open the APK and allow "Install unknown apps".

Or open the folder in Android Studio and build there (it may ask to set up Gradle 8.9).

## Architecture
`MainActivity.kt`: UI and capture flow. `Camera.kt`: MediaStore output, Camera2 report, grid.

## Status (nothing has been compiled or tested on a device)
Written: photo, 1080p-preferred video with audio, front/back, flash/torch, 1x/2x/4x and pinch zoom,
tap to focus (CameraX controller), exposure, grid, 3/10s timer, open last shot, capability report, Arabic/English.

Not built yet: gallery, photo editor, AI features (on-device or cloud), settings screen, HDR/multi-frame,
night mode, manual ISO/shutter/focus, resolution/FPS/aspect selection, extra rear lens, splash screen,
watermark, signed release APK.

## Test checklist
Permission allow/deny, photo, video with sound, front/back, background during recording,
low storage, Arabic layout. Use the Info button to record the phone's real camera capabilities.
