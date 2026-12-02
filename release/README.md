# TileYou 0.1.1 builds

`TileYou-0.1.1.apk` is the signed sideload build. `TileYou-play-0.1.1.aab` is the Play Store bundle: no call log, SMS, or photo-library permission. Both binaries are gitignored. The `.sha256` files are the checksums.

`TileYou-0.1.0.apk` and `TileYou-play-0.1.0.aab` are the previous release.

The signing key is `keystore/tileyou-release.jks`. It is gitignored. The passwords are in `keystore.properties`, also gitignored. Keep both if you want later versions to install over this one.

See [RELEASING.md](../RELEASING.md) for how to rebuild and publish.
