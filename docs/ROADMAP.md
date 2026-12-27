# Roadmap

The one place for what is done and what is next. Update it in the same commit as
the work it describes.

Last updated: 2026-12-27. **0.1.0 is released. Next up for 0.1.1: test a
real update from 0.1.0, then the remaining phone tests in stages 2, 5 and 6.**

## Picking this up

1. Read `AGENTS.md` (rules and layout), then `docs/ARCHITECTURE.md` (design and
   test results).
2. Set up JDK 17 and the Android SDK with platform 37.2 and build tools 36.0.0, and
   set `ANDROID_HOME`. The build never downloads SDK packages itself.
3. Check that everything passes before changing anything:

       ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug

   Expected: tests pass, 0 lint errors. The known warnings
   are target SDK, `InlinedApi` and `UseKtx` style hints.
4. Take the first unchecked item in the lowest open stage.

**Without a phone** you can write code, unit test it, lint and build. Do not tick
an item marked (phone) until it has run on a real phone. Leave it unchecked and add
"built, needs phone test".

**Ask the owner first** about new dependencies, commits, pushes, and anything
under "Open decisions".

## Open decisions

- [ ] **Google Play:** Play Protect blocks installs from browsers and file managers in some
  countries, so less technical users may need it. It needs a developer account, an
  accessibility declaration, and a build without the in-app updater
- [ ] **Play Protect appeal** for the GitHub version, filed by the owner
- [ ] **Developer verification**, which Google plans to require outside Google Play too

## Stage 1: service and lock

- [x] Accessibility service and shared `DeviceActions`
- [x] Lock from the app and the panel
- [x] Lock from the quick settings tile
- [x] Lock from the launcher shortcut

## Stage 2: handle, panel and volume

- [x] Draggable handle with saved position, size and opacity
- [x] Panel with volume, lock, power menu, flashlight and screenshot
- [x] All five streams, in sync with changes made elsewhere
- [x] Landscape
- [ ] Do Not Disturb prompt: built, needs phone test (phone)
- [x] "Hide on lock screen"
- [ ] Slider follows a real call, ringtone and alarm (phone)
- [x] Largest font size
- [x] Gesture navigation
- [ ] TalkBack, open keyboard (phone)

## Stage 3: wake

- [x] Wave to wake, including after 12 minutes locked
- [x] Sensitivity setting for slower waves: 1.5 seconds, or 3 with "Allow slower
  waves". The pocket test in stage 6 should be done with it on
- [x] "Test wake" screen

## Stage 4: power and battery alerts

- [x] Power menu from the panel
- [x] `BatteryAlertPolicy` with unit tests: alert at 20, 10 and 5 percent, once each
  per discharge cycle. Charging starts a new cycle. If the level jumps past several
  thresholds at once, alert only for the lowest
- [x] Remember which alerts were shown, so a restarted process does not repeat them
- [x] Notifications for 20 and 10 percent. A loud alert for 5 percent, with a setting
  to turn it off
- [x] Battery listening owned by the accessibility service, with no polling
- [x] A way to test without draining the phone. No app code needed, Android can fake
  the level. Ask the owner first, because the 5 percent alert is loud:

      adb shell dumpsys battery unplug
      adb shell dumpsys battery set level 20
      adb shell dumpsys battery reset

- [x] "My power button is broken" setting. When on, warn before the power menu:
  "Your power button may not turn this phone back on. Choose Restart, not Power
  off."
- [x] Alerts shown on a phone, with the alarm sound playing at 5 percent
- [x] The 5 percent alert with the loud setting off

## Stage 5: setup and help

Built with Jetpack Compose and Material 3 (owner's decision, 2026-12-26). The handle
and panel stay plain Views, so Compose loads only when the app is opened.

- [x] Add Compose: compiler plugin 2.2.10, BOM 2026.12.00, `material3` and
  `activity-compose` 1.13.1. Anything beyond these, such as a navigation library,
  needs separate approval
- [x] Compose theme that reads its colors from `res/values/colors.xml`
- [x] Shrink the release build with R8. The APK is 1.8 MB with the setup screens,
  and was 0.3 MB before any Compose screen
- [x] Test the shrunk build on a phone
- [ ] Record memory use before and after opening a Compose screen (phone)
- [x] Ask which buttons are broken: power, volume up, volume down. Turn on only
  what is needed
- [ ] Explain in plain words why accessibility access is needed and that the app
  does not read the screen, then open the right settings page. Shown on the
  phone, the settings button is not tested yet (phone)
- [ ] Steps for "Allow restricted settings" on sideloaded installs. Shown on the
  phone, the app info button and a real restricted install are not tested yet (phone)
- [x] Status screen with a Fix button each for accessibility, notifications, battery
  optimization and the wake service
- [ ] Show when Android refuses to start the wake service. Built as "Not running" on
  the status screen. Not seen on a phone yet, since the service cannot be stopped from
  outside (phone)
- [x] Rescue guide: the app cannot turn on a phone that is off. Cover keeping it
  charged, scheduled power-on, and models that start when plugged in. Mark these as
  model-dependent
- [x] Tip: many phones already have double-tap to wake, so try that first
- [x] Replace the temporary main screen with status and settings in Compose.
- [x] Weekly update check with a setting, and installing updates from inside the app
- [ ] Updates checked on a phone, including that no file is left behind and accessibility
  access stays on (phone)

## Stage 6: final testing and release

- [ ] 9 of 10 waves work after 10 minutes locked (phone)
- [ ] No accidental wakes in 30 minutes in a pocket (phone)
- [x] Handle returns after a restart without opening the app, and before the first
  unlock
- [ ] Overnight battery use measured with wake on and off (phone)
- [ ] Works on Android 9 and on the newest version, at least in an emulator. Check the
  handle position on Android 9 and 10, which use a simpler way to avoid system bars.
  Ask the owner before downloading emulator images
- [x] Compile against SDK 37.2, which Compose needs
- [ ] Raise the target SDK from 36 to 37 and retest
- [x] Add `dataExtractionRules`, so no settings are copied to a new phone
- [x] Keep `WakeLog` out of release builds. It is a testing tool
- [ ] GitHub Actions running tests and lint. The workflow is written and starts only
  by hand. Run it once, then add pull requests and pushes to `main`
- [x] Issue template asking for phone model and Android version
- [x] Release key, `scripts/release.sh` and release workflow. See `docs/RELEASING.md`
- [x] Release workflow run on GitHub. It built, signed and drafted 0.1.0
- [x] Signed release APK published. The owner keeps the key, and it never enters the repo
- [x] Repo made public
- [x] `v0.1.0` tag and release
- [x] Social preview image set in the GitHub repo settings
- [x] Landing page built in `site/`
- [ ] Landing page live at https://unbutton.abdulsamad.dev. The owner creates the
  Cloudflare Pages project, then sets the address as the GitHub repo's website

## To evaluate after the pocket and overnight tests

- [ ] Could the accessibility service listen for the wave itself? That would remove
  `WakeSensorService`, its notification and two permissions. The original plan was a
  separate service, and some phones may stop listening more easily without it, so
  compare against the measured results and ask the owner before changing it

## Later, not in version 1

Pick up or shake to wake, restart through Shizuku, headset-button wake, scheduled lock and wake, per-app
volume, Back/Home/Recents buttons.
