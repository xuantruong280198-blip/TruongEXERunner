# Truong EXE Runner

Android starter project for Xiaomi Pad 6.

## Current scope
- Native Android starter UI
- Internet permission
- USB Host detection (device enumeration only; no generic driver passthrough yet)
- Android camera permission declaration (camera capture not wired yet)
- GitHub Actions debug APK build

## Planned integrations
- Wine + Box64 x86/x86_64 compatibility runtime
- Windows 10 compatibility profile (Wine version setting, not a real Windows 10 kernel)
- Browser with Web Serial API and USB permission bridge
- Camera bridge for Android cameras and UVC webcams
- In-app update checker backed by GitHub Releases

## Build
Run `gradle assembleDebug` with Android SDK installed, or use the included GitHub Actions workflow.

## Important
This is an early starter, not a working Windows emulator. Wine/Box64, Web Serial, camera capture, USB serial and in-app updates still require implementation and device testing.