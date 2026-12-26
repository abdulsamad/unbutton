Build an open-source native Android app called "Unbutton".
Package name and applicationId: dev.abdulsamad.unbutton
Subtitle: "Volume & Lock Controls"

## Goal

Old spare phones often have dead power or volume buttons. This app replaces
those buttons with on-screen controls and sensor gestures. It is initially for
my own use, sideloaded, with source on GitHub. It must be reliable, light on
battery, and usable one-handed on a slow phone.

Primary test device: the test phone (a low-RAM Android 13 phone).
Confirm its real Android version, RAM and sensors over adb before designing.

## Stack

- Kotlin, single Gradle module, minSdk 28, latest stable targetSdk.
- Jetpack Compose for the app screens. Plain Android Views for the overlay,
  to keep the always-running process small.
- No root, INTERNET permission, analytics, ads or accounts.
- Keep dependencies minimal. List them and ask me before adding any.

## Architecture

- One AccessibilityService owns the overlay and global actions.
- Overlay uses TYPE_ACCESSIBILITY_OVERLAY. Do not request
  SYSTEM_ALERT_WINDOW, as Android Go phones may block it.
- Service must not read screen content: canRetrieveWindowContent=false, and
  subscribe to no accessibility events unless one is proven necessary.
- Separate foreground service for wake sensors, running only when a wake
  gesture is enabled. Declare the correct foreground service type.
- Overlay, tiles and app screens all call the same action code.
- Make the accessibility service direct-boot aware, with its settings in
  device-protected storage, so controls can work before the first unlock
  after a restart. Verify this on the device.

## Version 1 features

### 1. Floating handle and panel

- Slim, draggable handle that snaps to the left or right edge and remembers
  its position. Adjustable size and opacity.
- Tap opens the panel. Tapping outside or 4 seconds idle closes it.
- Panel: volume slider with up/down/mute, Lock, Power menu, Flashlight,
  Screenshot. Touch targets at least 48dp.
- Handles rotation, display cutouts, keyboard and gesture navigation.
- Option to hide it on the lock screen.

### 2. Volume

- Media, ring, notification, alarm and call streams through AudioManager.
- Default slider controls the currently relevant stream; expand for all.
- Stay in sync when volume changes elsewhere.
- Handle fixed-volume devices, linked ring/notification streams, and Do Not
  Disturb access. Request that access only when needed.

### 3. Lock

- GLOBAL_ACTION_LOCK_SCREEN. Do not use Device Admin.
- Available from the panel, a quick settings tile and a launcher shortcut.

### 4. Wake without the power button

- Wave: two near/far proximity changes within about 1.5 seconds.
- Optional pick up or shake, off by default.
- Listen only while the screen is off. Prefer wake-up sensors; hold a partial
  wake lock only if the sensor needs one, and show a battery warning.
- Ignore gestures for 2 seconds after locking and while the sensor stays
  covered, to prevent pocket wakes. Add a sensitivity setting.
- Check current docs for the supported way to turn the screen on, including
  TURN_SCREEN_ON rules on newer Android versions.
- After waking, request keyguard dismissal where allowed. Never attempt to
  bypass a PIN, pattern or password.
- Hide methods the hardware does not support. Include a "Test wake" screen.

### 5. Power

- Open the system menu with GLOBAL_ACTION_POWER_DIALOG. The app cannot
  restart or power off the phone directly, so do not imply that it can.
- If the user said their power button is broken, first warn: "Your power
  button may not turn this phone back on. Choose Restart, not Power off."
- Low-battery alerts at 20, 10 and 5 percent, once per discharge cycle.
  The 5 percent alert is loud, with an option to disable it.

### 6. Setup and help

- Ask which buttons are broken: power, volume up, volume down. Enable only
  the relevant features.
- Explain in plain words why accessibility access is needed and that the app
  does not read the screen. Then open the correct settings page.
- Include steps for "Allow restricted settings" on sideloaded installs.
- Status screen: accessibility, notifications, battery optimization and wake
  service, each with a Fix button.
- Rescue guide: the app cannot turn on a phone that is off. Explain keeping it
  charged, checking for scheduled power-on, and that some models can boot
  when plugged in. Mark these as model-dependent. Do not run bootloader
  commands or suggest unlocking the bootloader without a data-wipe warning.

## Design

- Dark, high contrast, large controls, minimal text. Support TalkBack, large
  fonts and reduced motion. Draw simple icons as local vector drawables. Material Design 3 (Expressive) is the
  core. Emil Kowalski's design philosophy and apple design skill add the polish

## Later, do not build now

- Restart through Shizuku, headset-button wake, scheduled lock/wake, per-app
  volume profiles, Back/Home/Recents buttons, Play Store release.

## Rules

- Existing apps "Volume" (com.iprototypes.volume) and "Lock screen"
  (rk.android.app.lockscreen) are references for behavior only. Do not
  decompile them or copy code, assets or branding.
- Another session may be using the same phone over adb. Do not restart it,
  kill the adb server, uninstall apps or change other apps' settings. Ask
  before anything that interrupts the screen.
- Installing or updating our own debug build is fine.
- Never commit keystores, tokens or local.properties.
- Ask before committing or pushing.

## Process

1. Inspect the device, verify the uncertain APIs against current Android docs,
   then give me a short plan with risks. Wait for my approval.
2. First build a small wake prototype: lock, wait 10 minutes unplugged, wave to
   wake. This is the riskiest feature. Report the results before continuing.
3. Build in this order: service and lock, panel and volume, wake, power and
   battery alerts, setup and help.
4. Unit test the gesture detection, battery alert logic and stream selection.
   Run tests, lint and a debug build after each stage.

## Done when, on the test phone

- Volume, lock, wake and the power menu all work without physical buttons.
- Wave wakes the phone in at least 9 of 10 tries after 10 minutes locked.
- No accidental wakes during 30 minutes in a pocket.
- The handle returns after a restart without opening the app.
- Overnight battery use with wake on and off is measured and reported.
- README covers features, permissions, privacy, limitations, build steps and
  tested devices. Include a GPL-3.0 LICENSE.

Report honestly anything that does not work or was not tested.
