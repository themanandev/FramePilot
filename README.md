# FramePilot Balance

[![Download APK](https://img.shields.io/badge/Download-Android_APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/themanandev/FramePilot/releases/download/v0.5.3/FramePilot-Balance-0.5.3.apk)

**Android only · Android 10+ · Java · Camera2 · Prototype 0.5.3**

FramePilot is a portrait camera that can choose a tighter crop and trigger the shutter for you. It scores candidate frames on your phone using visual balance, subject separation, clipping and clutter. It works offline without an account.

## Take your first shot

1. Allow camera access and point the rear camera at a scene. Try placing two objects apart on a table.
2. Start at 1× and tap the sparkle. Hold still while the app picks a crop and takes a photo. Compare with a manual shot.
3. Compare Auto and Original. Choose a look, then save the version you prefer. Check the result in your gallery.

Auto deliberately zooms in, typically to at least 1.65× or 1.4× for separated subjects. A higher starting zoom sets the minimum, up to 8×. Try manual capture when you want the whole scene. Text, lamps and busy backgrounds can draw the crop away from your subject.

## What the export does

The large JPEG is interpolated to 5760 × 7680 pixels. It cannot recover lost optical detail. Digital zoom can soften the image and export can be slow on lower-memory phones. Use Save native if encoding fails.

## Build a debug APK

Use JDK 17, Gradle 8.10.2 and Android SDK Platform 35 with Build Tools 35.0.0. Set ANDROID_HOME to your SDK directory or configure the SDK in Android Studio. This source tree uses an installed Gradle, with no bundled wrapper. From the directory containing settings.gradle run

```sh
gradle :app:assembleDebug
```

Install app/build/outputs/apk/debug/app-debug.apk on an Android 10+ phone with a rear camera. Android may reject an update if a previous test build used a different signing key. Back up important data before removing an older build.

## Source guide

| File | Responsibility |
| --- | --- |
| Main.java | Camera lifecycle, controls, capture and saving |
| Scout.java | Scores potential crops |
| AutoShot.java | Coordinates zoom and shutter timing |
| Enhance.java | Adjusts color and tonal range |
| EightK.java and JpegBands.java | Encode and assemble the large JPEG |

The Java files live in [the app source directory](app/src/main/java/in/manan/framepilot). See [camera notes](docs/Camera-notes.md) and [test instructions](CONTRIBUTING.md).

## Privacy and project status

The manifest requests camera access only. The app prepares exports in private cache, writes saved photos to shared media and remembers the last saved photo URI locally. There is no networking permission or analytics SDK. Your gallery may separately sync saved images.

This is an experimental Android project. Rear sensor orientation, autofocus and export performance need testing across devices. The project uses the MIT license in [LICENSE](LICENSE).
