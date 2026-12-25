# FramePilot Balance 0.5.3

This separate test app uses the v0.5.1 source with the original v0.5 camera, filters and export. It runs alongside the earlier FramePilot package. No APK or signing credentials are distributed in this source tree.

At 1×, tap the sparkle. Auto always zooms in. The minimum is 1.65×, or 1.4× for a pair of separated subjects. On each preview, it compares framing at multiple scales using regional shape separation, visual balance, space around subjects, highlight and shadow clipping, and background clutter. A manually chosen zoom remains the minimum, up to 8×. The algorithm evaluates visual patterns and cannot know the photographer's intent. A patterned subject or an unusual scene may be misidentified.

After editing, the app prepares a 5760 × 7680 JPEG in its private cache. The 7680-pixel long edge maintains portrait 3:4 framing. Upscaling uses filtered interpolation, not AI detail synthesis. Tap the progress button to queue a save or Save 8K when ready. Changing the look or border triggers a new export on Save. Retake clears the pending export. If encoding fails, Save native uses the capture resolution. Verify export dimensions in the phone gallery and inspect the image at full size. The desktop ExportTest checks JPEG band assembly with ImageIO. The Android YuvImage encoder requires on-device testing.
 
Every shot opens with Auto selected. Auto measures the image brightness and tonal range, adjusts exposure, brightness, shadows, highlights, contrast, saturation, vibrance and edge detail, and keeps the original available for comparison. Select Original for an unedited photo. Save writes the selected version. If memory is low, the app falls back to Original.

Android 10+ phone prototype. Open the FramePilot folder in Android Studio with SDK 35, JDK 17 and Gradle 8.10.2. The installed Gradle command from the project root is `gradle :app:assembleDebug`. A Gradle wrapper and signing credentials are excluded.

## Testing

Allow camera permission. Manual zoom ranges from 1× to 8×. The selected zoom is the minimum for the next automatic shot. Select 8× then tap the sparkle to force maximum digital zoom. Point the rear camera at a still scene in portrait and tap the gold sparkle. Hold steady until the review appears. Tap × during analysis to cancel. The white shutter captures manually. Tap a look and border, then Save to write a JPEG to Pictures/FramePilot. Retake discards the unsaved shot. The bottom left thumbnail opens the last saved image.

Check rotation, subject placement and sharpness against the preview. Test cancelling, resuming after opening the gallery, and denying permission. If permission prompts are disabled, grant Camera in Android app settings.

## Design and limitations

Camera2 preview and JPEG capture. The analyzer scores local detail, bright subjects, warm colors and contrast on a small preview. It locks on similar samples or after about 1.35 seconds, zooms in and triggers the shutter automatically. The target is an estimate and can favor lamps, text or clouds. Digital crops reduce output resolution. The app assumes a portrait phone with a landscape rear sensor. No network permission, account, cloud model or analytics. Only explicitly saved photos persist in shared media. The app stores the last saved photo URI in private preferences.

This is a test build. Validate on real phones, review branding and current Play requirements, select a permanent application ID and use a private release signing key before publishing. Rebuild with your own key. A different signing key may require uninstalling the test build first.
