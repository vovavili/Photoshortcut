# Photo shortcut

<p align="center">
  <img src="assets/photo-shortcut-overview.jpg" alt="Photo shortcut crop editor, Pixel Launcher widget, and settings screen" width="900">
</p>

Photo shortcut is a small Android widget for opening one chosen image quickly. Pick an image, select the square highlight shown on the home screen, then tap the widget to open the original image in your usual photo viewer.

This app is built and tested for **Pixel Launcher**. It may work with other launchers, but there are no guarantees.

## Install

Download the APK from [GitHub Releases](https://github.com/vovavili/Photoshortcut/releases/latest).

You can also add this repository to [Obtainium](https://github.com/ImranR98/Obtainium) to receive updates from GitHub Releases:

```text
https://github.com/vovavili/Photoshortcut
```

The current APK is signed with the developer's local Android debug key. Future updates must use the same signing key for Android and Obtainium to install them over an existing version.

## Use

1. Add the Photo shortcut widget to Pixel Launcher.
2. Choose an image.
3. Drag and pinch to select the square highlight.
4. Tap Save.

Tap the widget to open the original image. Long-press the widget and use Pixel Launcher's reconfigure action to replace the image or adjust its highlight.

## Build

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
