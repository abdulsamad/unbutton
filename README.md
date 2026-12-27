<p align="center">
  <img src="docs/images/logo-squircle.svg" width="128" height="128" alt="Unbutton logo">
</p>

<h1 align="center">Unbutton</h1>

<p align="center">
  Volume and lock controls for Android phones with broken buttons.<br>
  No root, no ads, no tracking.<br>
  <a href="https://unbutton.abdulsamad.dev">unbutton.abdulsamad.dev</a>
</p>

<p align="center">
  <a href="https://github.com/abdulsamad/unbutton/releases/latest"><img src="https://img.shields.io/github/v/release/abdulsamad/unbutton?color=FFC91F&labelColor=1B1B1F" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-9%2B-FFC91F?logo=android&logoColor=white&labelColor=1B1B1F" alt="Android 9 or newer">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--only-FFC91F?labelColor=1B1B1F" alt="License: GPL-3.0-only"></a>
</p>

<p align="center">
  <img src="docs/images/panel.png" width="320" alt="The Unbutton panel: a volume slider with minus, plus and mute, and buttons for lock, power menu, flashlight and screenshot">
</p>

Old phones often outlive their buttons. Unbutton puts the power and volume
buttons on the screen, and lets you wave at the phone to wake it.

> **Status: early version.** The features below work on one test phone. See
> [what has been tested](#tested-on) before you rely on it.

## Features

- **Floating handle.** A slim bar on the screen edge. Drag it anywhere, flick it
  to the other side, and change its size and opacity.
- **Volume.** One slider for the sound that matters right now, or all five: media,
  ring, notifications, alarm and call.
- **Lock.** From the panel, a quick settings tile or an app shortcut.
- **Wave to wake.** Pass a hand over the top of the screen to turn it on.
- **Power menu, flashlight and screenshot.** One tap each.
- **Low-battery alerts.** At 20, 10 and 5 percent, with a loud one at 5 that you can
  turn off. A phone with a dead power button may not start again once it is empty.
- **Power button warning.** If yours is broken, Unbutton reminds you to choose
  Restart instead of Power off.
- **Guided setup and status.** Turns on only what you need, and shows what is not
  working with a button to fix it.
- **Updates.** Tells you when a new version is out and installs it when you agree.
- **Rescue guide.** What to try if your phone turns off and the power button is dead.

What is planned next: [roadmap](docs/ROADMAP.md).

## Install

1. On your phone, download `unbutton.apk` from the
   [latest release](https://github.com/abdulsamad/unbutton/releases/latest) and open it.
2. Open Unbutton and follow the setup.
3. When you turn on accessibility access, leave the **Unbutton shortcut** off. Android adds
   a button for it, and tapping that button turns Unbutton off.

**If the app is not installed:** in some countries, Google Play Protect blocks apps that
use accessibility access when they come from a browser, messaging app or file manager.
Scam apps often abuse that access, so please leave Play Protect on. You can install from a
computer with [adb](https://developer.android.com/tools/adb) instead:

```sh
adb install unbutton.apk
```

## Permissions

| Permission | Why it is needed |
|---|---|
| Accessibility service | Shows the handle, locks the screen, opens the power menu and takes screenshots |
| Foreground service | Listens for a wave while the screen is off. Runs only when wave to wake is on |
| Keep awake | Held for up to 25 seconds while you test wave to wake, so the screen can come back on |
| Notifications | Low-battery alerts, and showing that wave to wake is running |
| Do Not Disturb access | Optional. Only for changing ring volume while Do Not Disturb blocks it |
| Internet | Only for Unbutton's own updates: finding the newest version on GitHub and downloading it |
| Install apps | Optional. Only for installing Unbutton's own updates. Android asks you each time |

## Privacy

Unbutton cannot read your screen: it does not request that access. There are no
analytics, ads or accounts.

It uses the internet for one thing: its own updates. About once a week it asks GitHub
for the newest version number, and it downloads an update only when you tap **Update**.
It sends nothing about you, your phone or how you use it. GitHub sees your IP address,
as any website does. To stop the weekly check, turn off **Check for updates** in settings.

All of the internet code is in one short file,
[GitHubReleases.kt](app/src/main/java/dev/abdulsamad/unbutton/update/GitHubReleases.kt).
Android installs an update only if it is signed with the same key as the app you have.
Updates leave no files behind.

## Limitations

- It cannot turn on a phone that is off.
- It cannot restart or power off the phone itself. It opens the system menu, where
  you choose.
- It cannot bypass a PIN, pattern or password.
- Wave to wake needs a proximity sensor that works while the phone sleeps. The
  option is disabled on phones without one.
- Slow waves are ignored. Cover and uncover the sensor within 1.5 seconds, or
  turn on "Allow slower waves" for 3 seconds.
- The handle stays above the keyboard and can cover its edge. Drag it away if it
  is in the way.

## Tested on

| Phone | Lock, panel and volume | Wave to wake |
|---|---|---|
| Low-RAM phone, Android 13 | Works, including with a PIN and after a restart | Works, including with a PIN and before the first unlock after a restart |

Not tested yet: other Android versions, waking from deep sleep, accidental wakes in a
pocket, battery use overnight, TalkBack, and volume during calls and alarms. A hand passing
close over the phone can also wake it.

## Build

You need JDK 17 and the Android SDK (platform 37.2, build tools 36.0.0) with
`ANDROID_HOME` set. Android Studio is optional.

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open Unbutton and follow the setup.

Run the tests and lint with:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```

## Change the look

| To change | Edit |
|---|---|
| Any color, including the logo | `app/src/main/res/values/colors.xml` |
| Panel and button sizes | `app/src/main/res/values/dimens.xml` |
| Animation speed and easing | `app/src/main/java/dev/abdulsamad/unbutton/ui/Motion.kt` |
| Logo shape | `ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml` in `app/src/main/res/drawable/` |

After changing the logo or its colors, run `python3 tools/logo.py` to rebuild the
files in `docs/images` and `site/public`. The website has its own copy of the colors in
`site/src/styles/global.css`.

<details>
<summary>Logo files</summary>

| File in `docs/images` | Use |
|---|---|
| `logo-squircle.svg`, `logo-circle.svg`, `logo-rounded.svg` | Masked logo, ready to place anywhere |
| `logo-full.svg`, `icon-512.png` | Unmasked square, for stores that crop it themselves |
| `logo-mark.svg`, `logo-mark-dark.svg` | No background, for light and dark pages |
| `logo-black.svg`, `logo-white.svg` | Single color |
| `social-preview.png` | GitHub link preview |

</details>

How it works inside: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## License

Copyright (C) 2026 Unbutton contributors

Unbutton is free software under the [GNU General Public License v3.0](LICENSE)
(`GPL-3.0-only`). It comes with no warranty.
