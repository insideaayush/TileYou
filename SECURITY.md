# Security

TileYou is a home screen. A bug here can expose information the app was allowed to read, or can interfere with opening apps.

## Report a vulnerability in private

Please do not file a public issue for a security problem.

Once this repository is published on GitHub, use **Security → Report a vulnerability** so the report stays private. Until then, contact the maintainer directly.

Include the TileYou version, the Android version, and enough detail to reproduce the issue. Skip message bodies, phone numbers, and photos. A redacted log is fine.

Give the maintainer a few days to confirm before you discuss it in public.

## What helps

- A crash or a permission the app uses when its switch is off.
- Wallpaper or photo data readable by another app because of how TileYou stored it.
- The notification listener doing more than music controls and message counts.

## What does not belong here

- A request for a new tile or a visual change. Use a feature request.
- A bug that does not expose data or break the home screen's trust boundary. Use a bug report.
