# U & I — Android prototype

A two-person shared-paper concept for Android. The current first milestone is a small Compose UI prototype with sample papers and an in-memory create-paper flow.

## Build

GitHub Actions runs `gradle :app:assembleDebug` on pushes to `main` and uploads the installable debug APK as the `u-and-i-debug-apk` workflow artifact.

## Current limitations

This is an early prototype, not the complete product. Papers are currently held in memory and reset when the app process is recreated. Firebase authentication/synchronisation, persistent local storage, collaborative editing, drawing/photo/list editors, and the home-screen widgets are still to be implemented.
