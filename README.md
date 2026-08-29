# IRTOOLS

IRTOOLS is a clean-room Android utility application. It has no login or license key, stores its data locally, and does not contain Synex code or native libraries.

Version 1.1.0 adds **Automation Lab**, a self-contained Auto Game simulation for learning and testing scanner, task-runner, JavaScript bridge, and radar-status flows. It only operates on the local demo arena bundled with IRTOOLS.

## Build on GitHub

1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Choose **Run workflow**.
4. Download the **IRTOOLS-debug-apk** artifact after the job succeeds.

The workflow uses Java 17, Gradle 8.11.1, Android Gradle Plugin 8.9.2, and Android SDK 35.

## Local build

```shell
gradle :app:assembleDebug
```

The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.
