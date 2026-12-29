# Cadence for Android

A small app that shows the Cadence planner from files packed inside it. It runs on Android 8.1 and later.

## Safety

- Internet is the only permission.
- The page, its scripts and its font ship in the app. Nothing is loaded from a CDN.
- The app can only connect to the Cadence Supabase project, over HTTPS. A content security policy and the app's own request filter both enforce this.
- No link between the page and Android features, no file access, no cookies, no debugging.
- The saved login stays in the app's private storage and is left out of backups.

## Build

Needs Java 17 or later, Python 3, curl, zip, and on Ubuntu: `sudo apt-get install aapt apksigner zipalign dalvik-exchange`.

```
KEYSTORE=/path/to/cadence.p12 KEYSTORE_PASS=... ./build.sh
```

The signed app is written to `build/`. Downloads are checked against fixed SHA-256 values.

The app does not update itself. After changing `index.html`, raise `VERSION_CODE` in `build.sh`, build again and install over the old one. Android only accepts an update signed with the same key, so keep the key and its password safe and never commit them.
