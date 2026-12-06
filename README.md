# Truong EXE Runner

Android ARM64 project for Xiaomi Pad 6 (Snapdragon 870).

## Current build: 0.3.0
- Native tablet dashboard
- Import Windows .EXE files into app-private storage (import only; not executable yet)
- USB Host device enumeration
- Android network connectivity status
- Integrated Android WebView browser with URL/search navigation
- GitHub Actions debug APK build

## Not implemented
- Wine + Box64/Box86 Windows execution runtime
- Windows 10 compatibility profile (Wine configuration, not a Windows kernel)
- Web Serial API support or USB serial terminal/bridge
- USB camera/UVC and Android camera capture bridge
- In-app GitHub Releases APK updater

## Compatibility
The embedded browser is Android WebView. Android WebView does not expose the Web Serial API in this build, so websites that require `navigator.serial` will not yet work. USB Host detection is not equivalent to USB serial communication. Wine cannot load arbitrary Windows kernel drivers, and generic Windows USB passthrough is not automatic.

## Build
GitHub Actions workflow: `.github/workflows/android.yml`
