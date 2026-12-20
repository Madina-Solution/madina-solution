# Android build and release guide

## Local build

Prerequisites: JDK 17, Android SDK Platform 36 and Android Build Tools installed. From `android/`:

```bash
./gradlew --version
./gradlew testDebugUnitTest lintDebug assembleDebug -PAPI_BASE_URL=https://<confirmed-production-host>/
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. On this agent the sandbox has no Java runtime or Android SDK, so no local Gradle build, install test or APK artifact can be truthfully reported. GitHub Actions is configured to execute the build in a Java/Android-capable runner.

Set `API_BASE_URL` as a GitHub Actions repository variable (not a secret; it is a public endpoint) after confirming the canonical production host. The current default is a provisional Vercel URL.

## CI

`.github/workflows/android-ci.yml` runs on PR, main/arena branch pushes and manual dispatch. It validates the wrapper files, resolves Gradle dependencies, runs JVM tests and Android lint, builds a debug APK, then uploads reports and APK. Any critical command failure fails the workflow. CI must actually run in GitHub before it can be called passing.

## Signed release

1. Confirm package ID `com.madinasolution.android`, production API hostname, privacy policy, brand design and versioning with the owner. Package name remains provisional until Play Console checks uniqueness/ownership.
2. Create/retain the organization's upload keystore using an approved offline procedure. Do not generate or place credentials in this repository or chat. Enroll in Google Play App Signing when creating the Play app.
3. Configure the protected GitHub Environment named `google-play-release` with required reviewers and these secrets:
   - `ANDROID_UPLOAD_KEYSTORE_BASE64`
   - `ANDROID_UPLOAD_STORE_PASSWORD`
   - `ANDROID_UPLOAD_KEY_ALIAS`
   - `ANDROID_UPLOAD_KEY_PASSWORD`
4. Add repository variable `API_BASE_URL` for the final HTTPS origin.
5. Create an approved `vMAJOR.MINOR.PATCH` tag or manually dispatch with that tag in `ref`. Workflow refuses missing signing secrets and verifies APK signature, package ID, AAB JAR signature and SHA-256 checksums.
6. Workflow creates a GitHub Release with debug APK, signed APK, signed AAB, checksums and build metadata. It does **not** upload or publish to any Play track. Play publishing needs an explicit, separately reviewed Play Console step.

The `google-play-release` GitHub Environment and secrets must be configured by a repository administrator. Never put a keystore, password, private key, Firebase service account or Play service account JSON into Git. `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` is intentionally unused because automated Play distribution is not enabled.

## Play Store preparation checklist

- [ ] Confirm final unique application ID, app label, icon/adaptive icon and Android launch artwork.
- [ ] Confirm target SDK 36 meets the current Play deadline at the release date.
- [ ] Generate the signed AAB with owner-controlled upload key and enable Play App Signing.
- [ ] Publish privacy policy/support URL and complete Data safety, content rating and permission declarations.
- [ ] Create store listing, screenshots, feature graphic and Indonesian/English descriptions.
- [ ] Configure Play internal testing and verify install/update/signing on real devices.
- [ ] Implement and verify App Links and `/.well-known/assetlinks.json` against Play App Signing SHA-256.
- [ ] Complete account deletion/privacy obligations and review all data collection before enabling authentication/analytics/FCM.
- [ ] Obtain explicit owner approval before any production track publication.

No signed artifact, GitHub Release, Play listing or approval is claimed in this repository change.
