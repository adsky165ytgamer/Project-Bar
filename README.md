# Project Bar

Project Bar is a small native Android tool environment delivered through a persistent notification. Instead of opening a full application for every quick action, users can keep Project Bar in the notification shade and launch interactive tools from there.

The current release is **Project Bar 1.0**. It ships one fully implemented tool—**Calculator**—plus visual placeholders for Search and Voice. The project is intentionally small, dependency-light, offline-first, and easy to inspect.

## What it does

- Shows a persistent Project Bar notification after the user enables it.
- Provides collapsed and expanded notification layouts.
- Lets the user activate Calculator without opening the activity.
- Provides calculator keys directly inside the expanded notification.
- Persists the enabled state, active tool, calculator expression, and displayed value.
- Restores the notification after device reboot or application replacement when the user had enabled it.
- Handles Android 13+ notification permission and notification-channel state explicitly.
- Uses explicit immutable `PendingIntent`s and a non-exported action receiver.
- Works completely offline; the application declares no network permission and has no foreground service.

Search and Voice are currently inactive UI placeholders. They are deliberately rendered as disabled tools and have no action handlers in this release.

## Screens and user flow

1. Install the APK and open Project Bar.
2. Review the notification explanation and tap **Enable Project Bar**.
3. Grant `POST_NOTIFICATIONS` when Android asks for it.
4. Open the notification shade and locate the ongoing Project Bar notification.
5. Tap the Calculator tool button.
6. Expand the notification using Android’s normal expand gesture or arrow.
7. Use the calculator keypad without launching the activity.
8. Return to the app at any time to see permission status, active tool, and enable/disable controls.

If notifications are disabled globally or the Project Bar channel is blocked, the control panel explains the problem and provides a route to Android settings.

## Calculator

The calculator uses a small, deterministic evaluator rather than scripting or dynamic code execution. It uses `BigDecimal` arithmetic and supports:

- Decimal numbers
- Addition, subtraction, multiplication, and division
- Decimal point entry
- Clear (`AC`)
- Delete (`DEL`)
- Equals (`=`)
- Division-by-zero and malformed-expression errors

The calculator state is stored locally so the expression and displayed value survive process death and reopening the app.

## Architecture

```text
MainActivity
    ├── ProjectBarNotifier  -> notification channel, permission checks, post/update/cancel
    ├── ProjectBarStore     -> SharedPreferences persistence
    └── ProjectBar UI       -> onboarding, status, enable/disable/restore controls

ProjectBar notification
    ├── ProjectBarViews         -> collapsed and expanded RemoteViews
    ├── ProjectBarIntents       -> explicit immutable PendingIntents
    └── ProjectBarActionReceiver
            ├── loads persisted state
            ├── applies a tool/key action
            ├── saves the new state
            └── re-posts the same notification

BootReceiver
    └── restores the notification after BOOT_COMPLETED or MY_PACKAGE_REPLACED

CalculatorEngine
    ├── CalcKey        -> keypad vocabulary
    ├── CalculatorState -> expression/value state machine
    └── BigDecimal evaluator
```

### Source map

| Path | Responsibility |
|---|---|
| `app/src/main/java/com/projectbar/app/MainActivity.kt` | Permission onboarding, status display, and enable/disable/restore controls. |
| `.../data/ProjectBarStore.kt` | SharedPreferences-backed enabled flag, active tool, and calculator state. |
| `.../calculator/CalcKey.kt` | Calculator key definitions and tokens. |
| `.../calculator/CalculatorState.kt` | Immutable calculator state and key-press transitions. |
| `.../calculator/CalculatorEngine.kt` | Safe expression evaluation and formatted results. |
| `.../notification/ProjectBarNotifier.kt` | Notification channel, permission checks, posting, updating, and cancellation. |
| `.../notification/ProjectBarViews.kt` | Collapsed and expanded custom notification views. |
| `.../notification/ProjectBarIntents.kt` | Explicit immutable action `PendingIntent`s with unique request codes. |
| `.../notification/ProjectBarActionReceiver.kt` | Receives notification actions, updates state, and reposts the notification. |
| `.../notification/BootReceiver.kt` | Restores the notification after reboot or app replacement. |
| `app/src/main/res/layout/notification_project_bar_collapsed.xml` | Compact notification layout. |
| `app/src/main/res/layout/notification_project_bar_expanded.xml` | Calculator keypad and expanded notification layout. |
| `app/src/main/res/layout/activity_main.xml` | Main control-panel layout. |

## Android components and permissions

The manifest declares only two permissions:

- `android.permission.POST_NOTIFICATIONS` — requested only when the user chooses to enable Project Bar.
- `android.permission.RECEIVE_BOOT_COMPLETED` — used to restore the notification after reboot.

Components:

- `MainActivity` is the exported launcher activity.
- `ProjectBarActionReceiver` is non-exported and receives only the app’s own explicit notification actions.
- `BootReceiver` is non-exported and handles `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`.

There is no notification listener access, accessibility service, foreground service, network access, account integration, or analytics SDK.

## Build requirements

The project uses:

- Android application plugin `8.7.3`
- Kotlin Android plugin `2.0.21`
- Gradle `8.11.1` through the included wrapper
- JDK 17
- Android compile SDK 35
- Minimum Android SDK 26
- Target Android SDK 35

### Android Studio

Open the repository in Android Studio, allow Gradle sync to complete, and run the `app` configuration. Android Studio will use the project’s Gradle and Android plugin declarations.

### Command line

```bash
./gradlew assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

For a release artifact:

```bash
./gradlew assembleRelease
```

The release build is intentionally unsigned by the default project configuration. Sign it with the project owner’s private release keystore as described below.

## Release signing

Never commit a keystore, keystore password, key password, or signing credential file. Android updates require the same signing identity, so the release keystore must be backed up privately and used for every future version.

Example signing flow using Android Build Tools:

```bash
./gradlew assembleRelease

apksigner sign \
  --ks /secure/path/ProjectBar-release.keystore \
  --ks-key-alias projectbar \
  --ks-pass pass:'<store-password>' \
  --key-pass pass:'<key-password>' \
  --out ProjectBar-release-signed.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk

apksigner verify --verbose --print-certs ProjectBar-release-signed.apk
sha256sum ProjectBar-release-signed.apk
```

The published Project Bar 1.0 release was signed with the private `projectbar` release identity. The public certificate fingerprint is:

```text
SHA-256: 0c0e15372416e9dcb6c17ada2811375ca29a939ff0bfeb3458d30533b2e86f8d
```

The fingerprint is safe to publish and can be used to verify future release artifacts. The private keystore and its passwords are not part of this repository.

## Testing checklist

The project’s manual test flow is:

1. Install and launch the app.
2. Tap Enable and grant notifications.
3. Confirm the ongoing notification appears.
4. Confirm Search and Voice are visibly disabled.
5. Activate Calculator from the collapsed notification.
6. Expand the notification and test `10 + 5`, `25 - 8`, `6 × 7`, `100 ÷ 4`, and decimal input.
7. Test `AC`, `DEL`, and division by zero.
8. Close and reopen the app; confirm state remains correct.
9. Disable notifications in Android settings and confirm the app reports the blocked state.
10. Re-enable notifications and restore Project Bar.
11. Disable Project Bar in the app and confirm the notification is cancelled.
12. Reboot a test device and confirm restoration occurs only when Project Bar was enabled.

Android notification presentation varies by device manufacturer. The app does not use hidden APIs to force notification expansion; users expand the notification using the standard system gesture.

## Platform behavior and limitations

- Android does not expose a public API for a notification child button to force-expand its own notification. Selecting Calculator updates the notification and indicates that it is ready to expand.
- On Android 14 and later, an ongoing notification may still be swiped away depending on system policy. The delete action records the disabled state; the user can enable or restore it from the app.
- The expanded custom layout is deliberately compact because Android limits custom notification height. OEM notification styling may still clip or resize it.
- The current release has no cloud synchronization, network features, user accounts, or remote configuration.

## Privacy and security

Project Bar is offline-only. Calculator state is stored in the app’s private SharedPreferences. The notification action receiver is non-exported, and notification action `PendingIntent`s are explicit and immutable. No private signing material is included in the repository.

For vulnerability reports, please avoid publishing private keystores, passwords, or personal data in an issue. Contact the repository owner privately before disclosure.

## License

Project Bar is released under the MIT License. See [LICENSE](LICENSE).

Copyright (c) 2026 Manga Authority

## Release

- Version: `1.0`
- Version code: `1`
- Application ID: `com.projectbar.app`
- Release tag: `v1.0.0`
- Signed APK SHA-256: `cf98dacdfdb3e27da2b342ed9c46f8af66b59d8297437e5ed661dbf72dbaacca`
