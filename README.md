# IRTOOLS

IRTOOLS is a clean-room Android utility application. It has no login or license key, stores its data locally, and does not contain Synex code or native libraries.

Version 1.3.0 adds **URL Automation Flow**, an embedded browser with URL and game-name inputs, live H5/canvas/iframe detection, lobby/game/account-state classification, Bind Assist, game-card selection, enter-game detection, and an in-game watcher. The runner follows `WAIT_LOBBY → BIND_REQUIRED → SELECT_GAME → ENTER_GAME → WAIT_GAME → DONE` and reports a precise error when a step times out.

For a page you own, the optional clean-room hooks are:

```html
<meta name="irtools-authorized" content="true">
<section data-irtools-screen="lobby">...</section>
<main data-irtools-screen="game">...</main>
<input data-irtools-bind type="email">
<button data-irtools-action="collect">Collect</button>
```

The detector also recognizes common H5 canvases, game iframes/frameworks, lobby text, login forms, and bind/account text without these hooks. Custom selectors can be supplied by the owned page through `window.IRTOOLS_CONFIG`.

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
