# TileYou

TileYou is an Android home screen. Apps sit on tiles you can resize, and a few of those tiles can show what is happening right now: missed calls, unread messages, the next event, a photo, or the music that is playing.

It runs on Android 12 and newer. There is no account and no TileYou server. Optional access to calls, messages, calendar, photos, and notifications stays on the device and can be turned off in TileYou settings.

## Install

The signed build for this version is `release/TileYou-0.1.0.apk`, with an App Bundle beside it for Play. Checksums are in `release/TileYou-0.1.0.sha256`. Those binaries are produced locally and are not stored in git. See [RELEASING.md](RELEASING.md) before you attach them to a release.

Installing the release build over a debug install requires uninstalling the debug app first, because the two are signed with different keys. Uninstalling removes the home layout stored in the app.

Set TileYou as the home app from its settings screen, or from the system home-app picker.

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

- Home tiles in four sizes, with drag to rearrange and tap or drag to resize.
- Live tiles for the phone, messages, calendar, photos, and the current music session. Neighbors flip at different times.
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

## Project layout

- `app/` — the launcher
- `branding/` — icon sources and the Play listing image
- `.github/` — issue forms and the pull request template
- `CONTRIBUTING.md` — how to report a bug or send a change
- `PRIVACY.md` — what stays on the device
- `SECURITY.md` — how to report a vulnerability

## License

[Apache License 2.0](LICENSE). Copyright 2026 TileYou contributors.
