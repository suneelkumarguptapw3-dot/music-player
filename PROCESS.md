# Android Build Dependency Issues and Recovery Process

This document records dependency/build errors encountered while adding Android media-session support and building the Music Player app.

## 1. npm peer dependency conflict

### Error

```text
@jofr/capacitor-media-session@4.0.0
peer @capacitor/core@^6.0.0

The app uses:
@capacitor/core@^9.0.0
@capacitor/android@^9.0.0
```

npm's strict peer-dependency resolver stopped the `npm ci` step with `ERESOLVE`.

### What to do

Keep the existing `.npmrc` file:

```text
legacy-peer-deps=true
```

This is required for clean GitHub Actions installs when the media-session plugin declares Capacitor 6 peer dependencies but the app uses Capacitor 9.

Use:

```bash
npm ci
npx cap sync android
```

Keep `package-lock.json` synchronized with `package.json`.

### What not to do

- Do not remove `.npmrc` during a clean/cloud build.
- Do not run `npm install` locally and expect it to repair all peer conflicts automatically.
- Do not downgrade the entire app to Capacitor 6 without checking every installed Capacitor plugin.
- Do not use `--force` in the workflow unless the dependency incompatibility has been tested.

## 2. Gradle 9 rejects obsolete plugin ProGuard configuration

### Error

The Gradle build failed while evaluating:

```text
node_modules/@jofr/capacitor-media-session/android/build.gradle
```

The plugin used:

```groovy
getDefaultProguardFile('proguard-android.txt')
```

Gradle 9 reported:

```text
getDefaultProguardFile('proguard-android.txt') is no longer supported
```

### What to do

The repository patches the plugin after installation using `scripts/patch-media-session.js`:

```javascript
text = text.replaceAll(
    "proguard-android.txt",
    "proguard-android-optimize.txt"
);
```

The patch runs automatically through the npm `postinstall` script:

```json
"postinstall": "node scripts/patch-media-session.js"
```

For a clean build:

```bash
npm ci
npm run postinstall
npx cap sync android
cd android
./gradlew assembleDebug
```

If the plugin is reinstalled or package contents are recreated, the postinstall script must run again.

### What not to do

- Do not edit `node_modules` files without adding a reproducible postinstall patch.
- Do not commit `node_modules` fixes only.
- Do not restore `proguard-android.txt` in plugin configuration.
- Do not downgrade Gradle simply to hide the incompatibility; use a patch or update the plugin.

## 3. Android 14 foreground media playback permission

### Error

Android 14 showed:

```text
java.lang.SecurityException
Starting FGS with type mediaPlayback requires
FOREGROUND_SERVICE_MEDIA_PLAYBACK
```

### What to do

Keep these manifest declarations:

```xml
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
```

The foreground media-session plugin must also receive a matching manifest service declaration when its installed package provides one. Regenerate native files with:

```bash
npx cap sync android
```

### What not to do

- Do not omit `FOREGROUND_SERVICE_MEDIA_PLAYBACK` on Android 14 or newer.
- Do not manually add only the permission while missing the plugin's required service configuration.
- Do not use target SDK 37 with the plugin unless the foreground-service permission declarations are present.

## 4. Why ARM builds can fail

Native Gradle/Android builds should not be treated as reliable on the ARM/Termux host. Cloud builds avoid:

- Wrong local JDK or Android SDK versions.
- Missing Android SDK packages.
- Native Gradle cache differences.
- Architecture-dependent or stale build outputs.

### Preferred build flow

Use GitHub Actions:

1. Commit source changes, lockfile, manifest changes, and patches.
2. Push to `main` or `master`.
3. GitHub Actions executes `npm ci`.
4. `npm ci` runs `postinstall`.
5. GitHub Actions executes `npx cap sync android`.
6. GitHub Actions executes `./gradlew assembleDebug`.
7. Download `music-player-debug-apk` from workflow artifacts.

## 5. Safe dependency upgrade checklist

Before upgrading Capacitor or the media-session plugin:

1. Check compatible versions for `@capacitor/core`, `@capacitor/android`, `@capacitor/cli`, and the plugin.
2. Update all Capacitor packages together.
3. Run `npm ci` from a clean checkout.
4. Run `npx cap sync android`.
5. Inspect `android/app/src/main/AndroidManifest.xml`.
6. Inspect Gradle plugin build files for removed APIs or obsolete ProGuard settings.
7. Build through GitHub Actions before installing onto a device.

Do not upgrade only `@capacitor/core` or only `@capacitor/android`; mismatched Capacitor packages commonly cause plugin resolution and native build failures.
