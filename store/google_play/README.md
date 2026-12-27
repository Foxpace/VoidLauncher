# VoidLauncher on Google Play

Review the [en-US listing](listing-en-US.md), [artwork and upload order](asset-notes.md), [Console draft](play-console-answers.md), [privacy policy](https://tomasrepcik.dev/voidlauncher/privacy-policy) and [Google requirements](policy-references.md).

## Build and check

From the repository root, use Python 3 for staging, ImageMagick 7 and resvg for artwork, and Android SDK 37 with JDK 21 for Gradle.

```sh
./gradlew :app:testDebugUnitTest :app:validateDebugScreenshotTest
store/google_play/prepare.sh
./gradlew :app:assembleRelease :app:bundleRelease
python3 store/google_play/audit.py
```

After UI changes, run `./gradlew :app:updateDebugScreenshotTest`, review the references, then run the checks above. Commit the reviewed PNGs and listing. CI uses `python3 store/google_play/metadata.py` to validate the text and PNGs and stage only the named files under `build/google-play/metadata`.

## Release

Set Actions secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` for the registered upload key. Set `GOOGLE_PLAY_SERVICE_ACCOUNT_BASE64` to the encoded service account JSON with release and store listing access for `com.tomasrepcik.voidlauncher`.

The [release workflow](../../.github/workflows/release.yml) uses the commit’s UTC date and hour followed by the run number. Pushes and manual runs on `master` publish signed APKs and bundles on GitHub. Only pushes run [Fastlane](../../fastlane/Fastfile) with `bundle exec fastlane android internal`. The **main listing** changes at app level, including replacement of differing screenshots. The releases remain drafts.

The run number is the version code. Confirm it exceeds previous Play uploads. The lane reads the signed bundle from `AAB_PATH` and targets `internal`. If deployment fails, rerun the failed job to reuse the GitHub release.

In Play Console, enter the [privacy URL](https://tomasrepcik.dev/voidlauncher/privacy-policy), confirm the publisher fields and declarations, and check the Play-signed build before submitting for review. These steps remain manual.
