# Releasing TileYou

Version 0.1.1 is `versionCode` 2 and `versionName` `0.1.1` in `app/build.gradle.kts`.

## Signing key

The release key is created once and then kept. It is not part of the git history. Losing it means you cannot ship an update over an install that used it.

`keystore.properties` in the project root points at the keystore. It is gitignored. `keystore.properties.example` shows the shape:

```properties
storeFile=keystore/tileyou-release.jks
storePassword=change-me
keyAlias=tileyou
keyPassword=change-me
```

Create a keystore, if you do not already have the 0.1.0 key:

```bash
mkdir -p keystore
keytool -genkeypair -v \
  -keystore keystore/tileyou-release.jks \
  -alias tileyou \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=TileYou, O=TileYou, C=US"
```

Copy the example file to `keystore.properties` and set both passwords.

## Build the files

JDK 17 is required. Release builds do not fail on Android lint; this project has no lint baseline yet.

```bash
./gradlew :app:assembleGithubRelease :app:bundlePlayRelease
mkdir -p release
cp app/build/outputs/apk/github/release/app-github-release.apk release/TileYou-0.1.1.apk
cp app/build/outputs/bundle/playRelease/app-play-release.aab release/TileYou-play-0.1.1.aab
shasum -a 256 release/TileYou-0.1.1.apk release/TileYou-play-0.1.1.aab > release/TileYou-0.1.1.sha256
```

- `TileYou-0.1.0.apk` is what people sideload. It can read the call log, SMS, and photos.
- `TileYou-play-0.1.0.aab` is what Google Play uploads. It does not request those.
- `TileYou-0.1.0.sha256` is safe to commit. The apk and aab are gitignored.

The Play listing icon is `branding/playstore/tileyou-playstore-512.png`.

## Publish

The public repository is [insideaayush/TileYou](https://github.com/insideaayush/TileYou). The default branch is `main`.

Tag the commit you are shipping, push the tag, and publish the release with the notes from `CHANGELOG.md`:

```bash
git tag v0.1.1
git push origin v0.1.1
gh release create v0.1.1 --title "TileYou 0.1.1" --notes-file CHANGELOG.md \
  release/TileYou-0.1.1.apk release/TileYou-play-0.1.1.aab release/TileYou-0.1.1.sha256
```

Do not attach `keystore.properties` or the `.jks` file.

## Before you tag the next version

1. Raise `versionCode` by 1 and set `versionName`.
2. Add a section to `CHANGELOG.md`.
3. Build again and rename the files to the new version.
4. Tag `vX.Y.Z` on the commit you shipped.
