# Testing FramePilot

For a bug report, include the phone model, Android version, starting zoom, steps, expected result and what actually happened. Use non-personal test scenes. Remove faces, location metadata, secrets and device identifiers before posting public examples.

## Desktop checks

Run `bash check.sh` from the project root with a JDK 17 or newer. The script compiles the desktop-compatible classes and runs seven checks using synthetic inputs. The export check creates a temporary full-size JPEG. It exercises band assembly using ImageIO. Android camera hardware and YuvImage still require phone tests.

## Phone checklist

- Deny camera permission, then grant it in Settings and reopen the app.
- Photograph one object, then two separated objects. Compare manual 1× against automatic framing.
- Start above 2× and check that automatic framing respects your starting zoom.
- Compare Auto and Original in a backlit scene. Inspect bright areas and shadows.
- Tap Retake during export and confirm no unwanted image appears in the gallery.
- Save a large photo and verify its dimensions. Put the app in the background and return to check camera recovery.

For a change, open a focused pull request. Include the reason, checks run and any remaining device limitations. Keep signing keys and local SDK paths out of commits.
