# Seminar 14 — Permissions

Android/Kotlin practice project for the Permissions seminar.

## Project information

- Project: `PermissionsLab`
- Package: `uz.ttpu.permissionslab`
- Language: Kotlin
- UI: Jetpack Compose
- Minimum SDK: 23
- Target SDK: 35
- Main topics: normal permissions, runtime permissions, special permissions, lifecycle refresh, one-time location, notifications.

> **Important:** This is a learning implementation based on the supplied Seminar 14 practice sheet. Run it in Android Studio and test it on emulators before submitting. Do not claim that an API-level test passed until you have actually run it.

## Requirements

- Android Studio (recent stable version)
- JDK 17
- Android SDK 35
- An emulator or Android device

## Open and run

1. Extract the ZIP file.
2. Open the `PermissionsLab` folder in Android Studio.
3. Let Gradle sync finish.
4. Select an emulator (API 30+ is recommended for the permission-state exercises).
5. Press **Run**.

The app has a simple menu with screens for network state, camera, overlay, location and notifications.

## Part A — Theory answers

### 1. Four decisions in the permission workflow

I would first check whether the feature can work without asking for a permission. If it cannot, I identify exactly which permission is needed. Then I check which permission category it belongs to, and finally I implement the correct request and denial flow. For example, choosing a photo through Android's system photo picker can avoid requesting broad storage access. That is better because the app asks for less access and the user has fewer reasons to worry about privacy.

### 2. Three permission categories

Install-time permissions are granted by the system during installation or when the app is updated, so the app normally does not show its own runtime dialog for them. Runtime permissions protect more sensitive data or actions; the app declares them in the manifest and asks the user while it is running. Special permissions are controlled through a dedicated Settings screen, where the user enables access manually. The category matters because each one has a different request and checking process.

### 3. Normal permissions

A normal permission gives access to a feature that has relatively low risk to the user's privacy or device. After it is declared in `AndroidManifest.xml`, Android grants it automatically, so there is no runtime dialog and no `checkSelfPermission()` flow. If the app tries to use a protected operation without the required manifest declaration, Android can throw a `SecurityException`. Examples from this topic include `INTERNET`, `ACCESS_NETWORK_STATE` and `VIBRATE`.

### 4. Signature permission

A signature permission is intended for apps signed with the same certificate as the app that declared it. It is declared with `android:protectionLevel="signature"`. In this example, Wallet can receive the permission only if it is signed with the same signing certificate as Bank. An unrelated third-party app signed by someone else will not receive it. The user does not get a normal permission dialog for this permission.

### 5. Install-time permissions

Install-time permissions are presented as part of the install/update permission information when applicable, rather than through a runtime dialog triggered by a button inside the app. The system grants them at installation or update according to the permission type and Android version. The two kinds discussed here are normal permissions and signature permissions.

### 6. Runtime permissions on older Android versions

Runtime permissions were introduced in Android 6.0, API 23. On Android 5.1, API 22, the newer runtime-permission model does not exist, so a permission that is runtime on modern Android is granted at install time if it is declared in the manifest. The lecture's `granted(kind, sdk)` model expresses this by treating a runtime permission as already granted when the SDK is below 23, while checking the user's grant state on API 23 and later.

### 7. Denial states and rationale

Before the first request, the permission has not been asked for, so `shouldShowRequestPermissionRationale()` is normally false and the app can show its request button. After one denial, the rationale value becomes true; the app should explain why the feature needs the permission and offer another request. After repeated denial, Android may stop showing the dialog and return a denial immediately; the rationale value is false again. At that point the app should explain how to enable access in Settings and provide an **Open Settings** button. The exact system behavior can vary with Android version and permission history.

### 8. Accompanist permission state

The `isGranted` branch runs when the permission is already allowed, so the screen can show that the camera is ready. The `shouldShowRationale` branch runs when the user denied it but Android indicates that an explanation should be shown; the app should explain and offer another request. The remaining branch is the not-granted state where the app can show a request button or, after repeated denial, a Settings option. `rememberPermissionState` keeps the permission state in Compose memory across recompositions instead of recreating it on every redraw. `@OptIn(ExperimentalPermissionsApi::class)` means the API is marked experimental and the developer explicitly accepts using an API that may change.

### 9. Requesting without Accompanist

The AndroidX Activity Result API can request a permission without an extra permission library. In Compose, `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` creates a launcher, and calling `launch(Manifest.permission.CAMERA)` starts the request. `ContextCompat.checkSelfPermission()` reads whether it is currently granted, while `ActivityCompat.shouldShowRequestPermissionRationale()` tells the app whether it should explain the request. Accompanist provides Compose-friendly state helpers, while the Activity Result approach uses AndroidX APIs directly and avoids that additional dependency.

### 10. Requesting precise and approximate location

`RequestMultiplePermissions` returns a `Map<String, Boolean>`. The app reads the result using the permission names as keys, for example `result[Manifest.permission.ACCESS_FINE_LOCATION]` and `result[Manifest.permission.ACCESS_COARSE_LOCATION]`. Android presents related location choices in one system interface because the two permissions describe levels of the same location feature. If the user denies both, the app should not pretend it has a location; it should keep the feature unavailable and explain that location access is needed if the user wants to use it.

### 11. Special permissions

Special permissions are not granted with the usual runtime permission dialog. The app sends the user to the relevant Settings page, and when the user comes back the app checks the permission again. The checks are:
- `SYSTEM_ALERT_WINDOW` — display content over other apps; check with `Settings.canDrawOverlays(context)`.
- `WRITE_SETTINGS` — modify system settings; check with `Settings.System.canWrite(context)`.
- `MANAGE_EXTERNAL_STORAGE` — broad access to shared storage; check with `Environment.isExternalStorageManager()`.
- `REQUEST_INSTALL_PACKAGES` — request installation of packages; check with `packageManager.canRequestPackageInstalls()`.
- `ACCESS_BACKGROUND_LOCATION` — access location in the background; check with `ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)`.
The last permission is a runtime permission with additional background-location restrictions, not a Settings special-access switch in the same sense as overlay access.

### 12. Refreshing overlay permission on return

The app must check the current value, open the Settings page if the user wants to change it, and check again when the Activity resumes. Settings does not call a result callback in this flow because the user is changing a system-level setting outside the app; the app simply becomes active again. `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)` lets Compose run the check when the screen resumes. The value should be updated from `Settings.canDrawOverlays(context)` so the Switch always reflects the real setting.

### 13. Background location request order

First request foreground location (`ACCESS_FINE_LOCATION` and/or `ACCESS_COARSE_LOCATION`). Only after the user grants foreground location should the app explain the background feature and request `ACCESS_BACKGROUND_LOCATION` separately. This staged approach makes the reason for background access clearer and follows Android's restrictions. The `SDK_INT >= Build.VERSION_CODES.Q` check is used because the separate background-location permission flow applies from Android 10, API 29; older versions use the earlier location permission model.

### 14. Permission groups

A permission group is a set of related permissions that Android may present together or manage through a shared user-facing interface. This can reduce repeated dialogs; for example, location permissions, contacts permissions and camera/microphone-related permissions are examples of permission areas/groups. The app must not rely on group membership because Android can change grouping and behavior between versions. It should always request and check the exact permission it needs.

### 15. Manifest declaration

A runtime request cannot replace the manifest declaration. If `CAMERA` is missing from `<uses-permission>`, the app has not properly declared the permission it wants to request, so the request flow will not work as intended. Install-time, runtime and special permissions all need the relevant manifest declaration; what changes is how the user/system grants them. `android:maxSdkVersion` is useful when a permission is needed only up to a particular Android version. For example, legacy `WRITE_EXTERNAL_STORAGE` can be limited to older versions so newer Android versions do not request an outdated permission.

### 16. Optional hardware feature

With `android:required="true"`, Google Play can filter out devices that do not have the camera. With `required="false"`, the app can be installed on those devices, but it must check `packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)` before offering camera functionality. In the lecture's `visibleOn` model, the four outcomes describe whether the feature is present and whether the app should expose the camera UI: required hardware present means show it; optional hardware present also means show it; optional hardware absent means hide/disable it gracefully; required hardware absent should not occur for a device that passed store filtering.

### 17. One-time permission

On Android 11, API 30, the user can grant certain permissions for only one time. The permission can be revoked after the app's process is no longer in use or after the app is no longer active, so a value read once can become outdated. The app should never keep a permission marked as granted forever. It should check again when the screen resumes, for example in `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`, and update the UI from the current permission state.

### 18. Auto-reset and revoking unused permissions

On Android 11 and later, Android can automatically reset sensitive runtime permissions for apps that have not been used for a long time. When the user opens the app again, the app should check permissions and ask only when the feature is needed. The user can manage this behavior in the app's permission/settings information; the lecture mentions `ACTION_AUTO_REVOKE_PERMISSIONS` for opening the relevant screen. On Android 13, `revokeSelfPermissionOnKill()` lets an app revoke a runtime permission it no longer needs. This is good for the user because the app does not keep access to information that is no longer required.

### 19. Changes across Android versions

- **API 23 (Android 6.0):** Android introduced the runtime permission model, so sensitive permissions can be requested while the app is running.
- **API 30 (Android 11):** Android added one-time permission choices for certain sensitive permissions and automatic permission reset for unused apps.
- **API 33 (Android 13):** Notifications became a runtime permission through `POST_NOTIFICATIONS`.

The app should request `POST_NOTIFICATIONS` only on API 33 and later because earlier Android versions do not define it as a runtime permission in the same way. A version check avoids requesting a permission on systems where that request flow is not applicable.

## Part B — Practical tasks

The project contains code for:
1. A standalone Kotlin denial-state model (`KotlinPlayground/PermissionModel.kt`).
2. Network status with `INTERNET` and `ACCESS_NETWORK_STATE` declared in the manifest; no runtime dialog is used.
3. Camera permission states and an option to open app Settings after repeated denial.
4. Overlay special access using the Settings screen and an `ON_RESUME` refresh.
5. Precise/approximate location requests and an `ON_RESUME` refresh for one-time permission changes.
6. `POST_NOTIFICATIONS` request on API 33+ and a test notification.

## Testing checklist

- [ ] Task 1: run the denial model and compare the four printed states.
- [ ] Task 2: toggle airplane mode and observe Online/Offline.
- [ ] Task 3: test camera allow, deny once, deny twice, and Settings.
- [ ] Task 4: enable and disable overlay access in Settings; confirm the Switch updates on return.
- [ ] Task 5: choose “Only this time”, background the app, return, and check the location state.
- [ ] Task 6: compare API 32 with API 34 for notification permission behavior.
- [ ] Capture the screenshots requested by the assignment.
- [ ] Make a separate Git commit for each task.

## Submission

Submit the GitHub repository link, screenshots of the required states, and this README. Add the API levels you actually tested and your real observation from Task 5 before submitting.
