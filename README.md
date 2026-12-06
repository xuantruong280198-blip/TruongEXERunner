# Truong EXE Runner

Android ARM64 project for Xiaomi Pad 6.

## Current build: 0.2.0
- Native tablet dashboard
- EXE file picker and import into the app's private storage
- Basic USB Host device enumeration
- Android network connectivity status
- GitHub Actions debug APK build

## Not implemented yet
- **EXE execution:** Wine + Box64/Box86 runtime is not included. Selecting an EXE only imports it; it does not run.
- Windows 10 compatibility profile (a Wine setting, not a real Windows kernel)
- Browser with Web Serial API and USB serial bridge
- Android camera / USB UVC camera bridge
- In-app GitHub Releases updater

## Device target
Xiaomi Pad 6, Snapdragon 870, Adreno 650, Android 14, ARM64.

## Important compatibility notes
Wine cannot load arbitrary Windows kernel drivers. Generic USB passthrough is not automatic. Web Serial requires a browser/runtime and Android USB permission bridge that support it. Camera support needs a separate Android-side capture bridge.
