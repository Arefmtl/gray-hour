# GrayHour

**Less color. Less scrolling. More of your time back.**

GrayHour is a small Android app that makes doomscrolling boring. After you
have spent **60 minutes in one day** inside a listed app (Instagram and X
are pre-added — you can add or remove any app), the screen turns
**grayscale while you are in that app**. Leave the app and color comes back
immediately. No lock, no lecture — color is the reward, and without it the
feed just stops pulling you in.

> **Honest note:** Android has **no per-app grayscale API**. GrayHour
> toggles the *system-wide* monochrome mode, but only while a listed app is
> in the foreground, and restores color the moment you leave it. That is the
> only thing Android allows — anything claiming per-app grayscale is doing
> the same trick.

[Persian README / راهنمای فارسی](README-fa.md)

## What v1 does

- **Today screen** — per-app timer: how much you used each listed app
  today, how much is left until grayscale, and whether the screen is gray
  right now. Total included.
- **Editable app list** — Instagram + X pre-added; add any installed app or
  remove one. The list is yours.
- **Grayscale after 60 minutes** — per app, per day. Count resets at
  midnight. Color returns when you leave the app (or when the watcher
  stops).
- **Setup screen** — a checklist: usage access, the one-time ADB grant, and
  notifications — plus a 5-second grayscale test so you can see the grant
  works before relying on it.
- **Persian-first UI** (RTL) with English strings included. Brutalist /
  minimal design: black, white, gray. No color anywhere — on purpose.

## What v1 does NOT do (yet)

- No per-app time limits other than 60 minutes (fixed for now).
- No app blocking or locking — only grayscale.
- No statistics history, no weekly reports, no cloud anything.
- No widget, no automation rules. Those can come later.

## Setup (once)

1. **Install the app** — build it below, or sideload the debug APK.
2. **Usage access** — open GrayHour → Setup → *Usage access* → allow
   "Usage access" for GrayHour. This lets the app read how long each listed
   app was in the foreground. The data never leaves your phone.
3. **One-time ADB grant** — this is what lets GrayHour switch the screen to
   grayscale. Android only lets the system write that setting, unless an app
   got this grant from a computer. **No root needed.**
   - On your computer, install Android platform-tools (`adb`).
   - On the phone, turn on **Developer options → USB debugging**.
   - Connect the phone and run:
     ```
     adb shell pm grant dev.arefmtl.grayhour android.permission.WRITE_SECURE_SETTINGS
     ```
   - Done. Unplug and never repeat it (unless you reinstall the app).
   - The command is also shown in the app (Setup tab) with a copy button.
4. **Start the watcher** — Setup → *Start watcher*. GrayHour runs as a
   foreground service with a small ongoing notification.

## Build

Requirements: Android Studio (Hedgehog or newer) **or** JDK 17 + Android
SDK (API 34).

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press Run.

> Note: `gradle/wrapper/gradle-wrapper.jar` is not committed here (it is a
> binary). If `./gradlew` fails with a missing-wrapper error, run
> `gradle wrapper` once with a local Gradle install — or open the project in
> Android Studio, which provisions Gradle for you.

## GitHub Actions — automatic APK build

Every push to `main` builds the debug APK automatically — and you can
also run it by hand from the repo's **Actions** tab → *Build debug APK* →
**Run workflow**. The workflow file is
`.github/workflows/android.yml`. A few minutes after the run starts, the
APK is ready to download from that run's **Artifacts**
(`grayhour-debug-apk`).

The workflow installs Gradle 8.7 itself, so it does not need the wrapper
jar that is not committed here.

## Permissions — and why each one exists

| Permission | Why |
|---|---|
| `PACKAGE_USAGE_STATS` | Read daily foreground time per app. Granted in Settings, not at runtime. |
| `WRITE_SECURE_SETTINGS` | Write the monochrome (daltonizer) setting. Granted once via ADB (see above). No root. |
| `FOREGROUND_SERVICE` + `SPECIAL_USE` | Keep the watcher alive while the screen is on. |
| `POST_NOTIFICATIONS` | The small ongoing notification Android requires for the service. |
| `RECEIVE_BOOT_COMPLETED` | Restart the watcher after a reboot, if it was on. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional: keep the watcher from being killed in the background. |

No internet permission. No account. No analytics. No data leaves the phone.

## How it works (short)

A foreground service polls every 15 seconds while the screen is on. It
reads the current foreground app and that app's foreground time today from
`UsageStatsManager`. If the app is listed and its daily total is ≥ 60
minutes, it writes `accessibility_display_daltonizer_enabled=1` and
`accessibility_display_daltonizer=0` (monochrome) to `Settings.Secure`.
Any other foreground app — or a total under the limit — writes the setting
back to off. Stopping the service always restores color.

## License

MIT — see [LICENSE](LICENSE). Made by [Ali Kazemi](https://github.com/Arefmtl).
