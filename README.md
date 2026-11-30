<p align="center">
  <img src="branding/playstore/tileyou-playstore-512.png" width="120" alt="TileYou icon">
</p>

<h1 align="center">TileYou</h1>

<p align="center">
  An Android home screen of resizable tiles, with live tiles for calls, messages, calendar, photos, and music.
</p>

<p align="center">
  <a href="https://github.com/insideaayush/TileYou/releases/download/v0.1.0/TileYou-0.1.0.apk"><img src="https://img.shields.io/badge/Download-APK%200.1.0-3B6939?style=for-the-badge" alt="Download the TileYou 0.1.0 APK"></a>
</p>

<p align="center">
  Android 12 and newer
  &nbsp;·&nbsp;
  <a href="https://insideaayush.github.io/TileYou/">Site</a>
  &nbsp;·&nbsp;
  <a href="https://github.com/insideaayush/TileYou/releases/tag/v0.1.0">Release</a>
  &nbsp;·&nbsp;
  <a href="release/TileYou-0.1.0.sha256">SHA-256</a>
  &nbsp;·&nbsp;
  <a href="PRIVACY.md">Privacy</a>
</p>

There is no account and no TileYou server. Optional access to calls, messages, calendar, photos, and notifications stays on the device and can be turned off in TileYou settings.

## See it

<p align="center">
  <img src="branding/playstore/listing/01-home.png" width="240" alt="What's happening, in tiles. Make the ones that matter bigger.">
  <img src="branding/playstore/listing/02-all-apps.png" width="240" alt="Type it, don't hunt. Search your apps, or jump by letter.">
  <img src="branding/playstore/listing/03-appearance.png" width="240" alt="It still looks like your phone. System colors, your shape, a little frost.">
</p>

<p align="center">
  <img src="branding/playstore/listing/04-actions.png" width="240" alt="Open the action, not the app. Pin a shortcut as its own tile.">
  <img src="branding/playstore/listing/05-screens.png" width="240" alt="Move a whole screen. Add one, hide one, or drag them into order.">
  <img src="branding/playstore/listing/06-settings.png" width="240" alt="You choose what it can see. Calls, messages, calendar, photos, notifications.">
</p>

## Install on a phone

1. Download [TileYou 0.1.0](https://github.com/insideaayush/TileYou/releases/download/v0.1.0/TileYou-0.1.0.apk).
2. Open the apk and allow your browser or files app to install it.
3. Open TileYou and set it as the home app. You can do that from its settings screen, or from the system home-app picker.

The [GitHub release](https://github.com/insideaayush/TileYou/releases/tag/v0.1.0) is the sideload build. The [Play build](https://github.com/insideaayush/TileYou/releases/tag/play-v0.1.0) is a separate App Bundle that does not request the call log, SMS, or the photo library. Checksums are in `release/`. The apk and aab are not stored in git. See [RELEASING.md](RELEASING.md) to build them again.

Installing the release build over a debug install requires uninstalling the debug app first, because the two are signed with different keys. Uninstalling removes the home layout stored in the app.

## Build

You need JDK 17 and the Android SDK.

```bash
./gradlew :app:assembleDebug
```

A release build is signed when `keystore.properties` is present. Copy `keystore.properties.example` and point it at a keystore you keep. Without that file, `assembleRelease` still produces an unsigned APK.

```bash
./gradlew :app:assembleRelease :app:bundleRelease
```

`versionName` for this release is `0.1.0` (`versionCode` 1).

## What it does

- Several home screens. Swipe between them, with All apps as the last stop. Hold the page dots to add, hide, delete, or reorder screens, and drag a tile from one screen to another.
- Home tiles in four sizes, with drag to rearrange and tap or drag to resize. The grid can be 2, 3, or 4 columns.
- Live tiles for the phone, messages, calendar, photos, and the current music session. Neighbors flip at different times.
- Long-press an app in All apps to pin one of its actions as its own tile.
- Tile color from the system Monet styles, plus frost, tint, shape, and icon size.
- A solid color or the wallpaper behind the tiles. Wallpaper blur can be previewed by holding **preview** in the appearance panel.
- An all-apps list with search, a letter index, and pin or unpin.

## Permissions

TileYou asks only for what a live tile needs, and each one has its own switch.

| Access | Used for |
|---|---|
| Call log | Count and name of new missed calls |
| SMS | Unread message count and a one-line preview |
| Calendar | Events left today, and the next event |
| Photos | A photo that fills the gallery tile |
| Notification listener | Music controls, and message counts from notifications |

Turning a switch off stops TileYou from using that access. It does not revoke the system grant, so turning it back on does not have to ask again.

The Play Store build keeps calendar, the notification listener, and wallpaper. Call log, SMS, and photo-library access are only in the sideload build. On Play, a photos tile is a picture you pick. Its privacy policy is [separate](https://insideaayush.github.io/TileYou/play/privacy.html).

## Project layout

- `app/` — the launcher
- `branding/` — icon sources, the Play listing image, and the screenshots above
- `.github/` — issue forms and the pull request template
- `CONTRIBUTING.md` — how to report a bug or send a change
- `PRIVACY.md` — what stays on the device
- `SECURITY.md` — how to report a vulnerability

## License

[Apache License 2.0](LICENSE). Copyright 2026 TileYou contributors.
