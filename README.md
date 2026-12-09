# Nexus Virtual Camera Diagnostic

Read-only diagnostic APK for checking Android virtual-device and virtual-camera API availability on the TECNO Spark 40C (KM4k), Android 15.

## Checks
- Device identity, Android release and SDK
- Virtualization and camera package features
- Presence of Android virtual-device and virtual-camera API classes
- Permissions granted to this ordinary app
- Camera IDs visible through CameraManager

## Important limitations
This app does not create or inject a virtual camera. It does not request privileged permissions, modify system settings, root the device, unlock the bootloader, or flash firmware. Finding an API class does not prove that an ordinary third-party app can register a system-wide camera. Android virtual-device APIs may require privileged permissions or an approved virtual-device association.

## Build
GitHub Actions will build a debug APK on pushes to main or when manually started from the Actions tab. Download the artifact named `nexus-virtual-camera-diagnostic`, extract it, and install `app-debug.apk`.
