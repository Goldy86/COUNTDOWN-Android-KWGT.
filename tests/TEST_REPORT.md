# COUNTDOWN Android + KWGT — test report

## Passed in the preparation environment

- Embedded `index.html` is byte-for-byte identical to the supplied working `COUNTDOWN_no_overlap_fixed (2).html`.
- SHA-256: `1fd2f8e8261fa52b4b735feef05e0e7716fc9346b184a1555a6a942368948cd5`.
- Original inline JavaScript passes `node --check`.
- KWGT selection logic tests pass: nearest future event, timestamp, theme color, no future event, malformed localStorage fallback.
- `CountdownKwgtSync.kt` compiles against lightweight Android/WebView/JSON API stubs.
- AndroidManifest.xml and styles.xml are well-formed XML.
- ZIP integrity checked after packaging.

## Not claimed as tested

- A complete Android APK build: Android SDK/Gradle are not installed in the preparation environment, and network access to download them is unavailable.
- Full Android compilation of `MainActivity.kt` against a real Android SDK.
- Actual photo selection / IndexedDB persistence on a physical Huawei tablet.
- Actual Broadcast reception and KWGT preset display on a physical tablet.
- Background synchronization after COUNTDOWN is closed. This version syncs while the app page is open.

## Photo isolation

No photo-related HTML code was changed. The Android WebView includes a file chooser for the existing HTML file input and uses WebViewAssetLoader so the page runs on a stable local HTTPS origin with browser storage support.
