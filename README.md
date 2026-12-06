# DnyrLab

**Offline-first Android device diagnostics and USB utility toolkit.**

## Current build
- Arabic right-to-left dashboard.
- Device model and Android version.
- Battery percentage, available internal storage, and available RAM.
- USB Host device detection for supported OTG devices.
- Basic offline repair guidance.
- GitHub Actions workflow configured to build a debug APK on pushes to `main`.

## Build
The CI workflow uses JDK 17 and Gradle 8.9:

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Safety and Android limitations
A normal Android app cannot silently run unrestricted ADB/fastboot commands against another phone, bypass screen locks or account protection, or flash arbitrary firmware. Advanced device operations require compatible hardware, explicit authorization, and supported vendor tools.

## Roadmap
1. Expand USB device information and safe connection diagnostics.
2. Add offline troubleshooting guides by symptom.
3. Add authorized ADB workflow documentation and connection checks.
4. Add exportable device diagnostic reports.
