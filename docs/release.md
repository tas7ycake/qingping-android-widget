# Publishing an Android build

Keep the signing key outside the checkout. CI builds a **debug** APK with a disposable key. Only use that artifact for testing. A release signed with a new key cannot update a previously installed private build signed with a different key.

1. For the first release, create a private release keystore in Android Studio and keep a secure backup. For updates, reuse it and increment both `versionCode` and `versionName` in [app/build.gradle.kts](../app/build.gradle.kts).
2. Run `./gradlew clean :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`. Check the [device acceptance list](testing.md). Review the merged release manifest and confirm that private preferences are excluded from transfers.
3. In Android Studio select **Build → Generate Signed Bundle / APK → APK → app**. Choose the release keystore, select the release variant and save the signed APK outside this repository.
4. Verify the signed file using your SDK's `apksigner verify --verbose --print-certs`. Compare the certificate fingerprint with the previous public release for updates. Compute a SHA-256 checksum with `sha256sum` or `Get-FileHash -Algorithm SHA256`.
5. Update [the changelog](../CHANGELOG.md), commit, then draft a GitHub Release from that commit with the tag matching the version, for example `v0.1.1`. Include the signed APK, checksum, supported Android version, tested device and known limitations. Mark the first field test as a pre-release.

Do not upload the keystore, signing passwords, private test account data, an unsigned APK or an APK from a different commit.
