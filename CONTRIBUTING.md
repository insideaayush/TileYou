# Contributing to TileYou

Thanks for taking a look. Issues and pull requests are both welcome.

## Before you open an issue

Search the open issues first. If one already describes the problem, add what you are seeing there instead of starting a second report.

Pick the form that matches:

- **Bug report** when something in the launcher is wrong or crashes.
- **Feature request** when you want the home screen to do something it does not do yet.
- **Question** when you are stuck setting TileYou up and it is not a defect.

Leave personal data out of the report. Do not paste call logs, message text, calendar details, photo names, or a screenshot that shows them. A description of the tile and the Android version is enough.

Include:

- TileYou version, from the about section in settings. This release is 0.1.0.
- Device model and Android version.
- Whether TileYou is the default home app.
- What you expected, and what happened instead.
- Steps that reproduce it, including tile size if the bug is on a live tile.

Crashes are much easier to fix with a stack trace. You can capture one with:

```bash
adb logcat -d *:E
```

Delete any lines that contain phone numbers, message bodies, or notification text before you paste the trace.

## Suggesting a change

Describe the job the home screen should do, not only the control you have in mind. A short note about the tile size you use, and whether the wallpaper is a still image or a live wallpaper, helps when the change is visual.

## Sending a pull request

1. Fork the repository and create a branch from `master`.
2. Keep the change focused. A bug fix and a redesign belong in separate requests.
3. Build with JDK 17:

   ```bash
   ./gradlew :app:assembleDebug
   ```

4. Try the path you changed on a device running Android 12 or newer. Say what you tried in the pull request.
5. Do not commit `local.properties`, `keystore.properties`, keystores, or release binaries.

The pull request template asks for a summary and a test plan. Fill both in.

By submitting a change you agree it can be included under the [Apache License 2.0](LICENSE).

## Code notes

The UI is Jetpack Compose. Home tiles, the all-apps list, and settings share one activity. Live data is read in `app/src/main/java/com/tileyou/launcher/live/` and only when the matching access switch is on.

A few choices are deliberate:

- The window keeps showing the system wallpaper. Do not clear `FLAG_SHOW_WALLPAPER` or mark the window translucent.
- Tile colors stay on the system Monet styles. Solid colors are for the home background.
- Settings is a full screen. The appearance panel is the bottom sheet over the home screen.
- Do not request all-files access. Photo tiles use the photo permission or a picked image.

## Conduct

Be specific and kind. Criticism belongs on the change, not the person. Harassment, personal data from someone else's device, and spam will be removed. See [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
