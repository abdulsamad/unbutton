# Unbutton - agent guide

Native Android app that replaces broken power and volume buttons with an
on-screen handle and sensor gestures. Package: `dev.abdulsamad.unbutton`.

- `docs/ROADMAP.md` says what is done, what is next, what must pass before release,
  and what is out of scope for version 1. Start there.
- `docs/ARCHITECTURE.md` holds the design, device facts, risks and open checks.
- This is the only agent instruction file. Do not add `CLAUDE.md`.

## Goal

Keep old phones with dead buttons usable. The app must be reliable, light on battery,
and easy to use one-handed on a slow phone. When a feature conflicts with that, the
goal wins.

## Current state

Working: lock (app, tile, shortcut), wave to wake, and the handle and panel with
volume, power menu, flashlight and screenshot. Low-battery alerts and the
power button warning.
`MainActivity` shows status, settings and tests. The wake log is in debug builds only.
`TestWakeActivity` checks a real wave.
`GuideActivity` is the rescue guide. Setup opens
on first launch. Both are Compose. Library dependencies are Compose Material 3
and `activity-compose` only.
JUnit 4 is used for tests only.

## Build

    ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    adb install -r app/build/outputs/apk/debug/app-debug.apk
    ./gradlew --stop

Stop Gradle when done to free memory. `gradle.properties` caps it on purpose.
SDK packages are never downloaded automatically, so ask before raising
`compileSdk`.

## Layout

Everything lives in `app/src/main/java/dev/abdulsamad/unbutton/`:

| Path | Owns |
|---|---|
| `action/` | `DeviceActions`: the single entry point for lock, power menu, screenshot, flashlight |
| `service/` | `UnbuttonAccessibilityService`: overlay lifetime and global actions |
| `overlay/` | Handle and panel, plain Views |
| `ui/` | Shared Views and motion values: `MorphButton`, `LevelSlider`, `Motion` |
| `volume/` | AudioManager access and stream selection |
| `wake/` | Sensor foreground service, wave detection, wake activity |
| `power/` | Low-battery alert rules |
| `update/` | Weekly update check, download and install. The only internet code |
| `settings/` | Settings in device-protected storage |
| `screens/` | Compose app screens and theme, and `SystemAccess` for permission state |
| `MainActivity.kt` | Hosts the main screen. Opens setup first |

To test waking without a hand (debug builds only):

    adb shell am broadcast -n dev.abdulsamad.unbutton/.wake.DebugWakeReceiver

To test installing an update without a release (debug builds only, reinstalls the same
build, and needs the app open and allowed to install apps):

    adb shell am broadcast -n dev.abdulsamad.unbutton/.update.DebugUpdateReceiver

## Website

`site/` is the Astro landing page for https://unbutton.abdulsamad.dev. It is separate
from the Gradle build, and Astro is its only dependency.

    cd site && pnpm install
    pnpm dev
    pnpm build && pnpm preview    # the CSP applies only here, not in dev

- Cloudflare Pages deploys it from `main` when a commit touches `site/`: root directory
  `site`, build command `pnpm run build`, output `dist`. Node and pnpm versions are set
  there too, so the owner must update them if `site/.node-version` or `packageManager`
  changes.
- Cloudflare Web Analytics, turned on in the dashboard, is the only outside script. The CSP
  allows it, and the footer tells visitors. Add no other third-party scripts or remote
  fonts. The CSP blocks inline `style` attributes.
- `site/src/components/Phone.astro` is a demo of the panel. Update it, and the page text,
  when the panel, permissions, limits or tested phones in `README.md` change.
- `tools/logo.py` writes the favicon, touch icon and `og.png` in `site/public/`.

## Invariants

- Overlay, tile, shortcut and app screens all go through `DeviceActions`.
- The accessibility service never reads the screen:
  `canRetrieveWindowContent=false` and no event subscriptions.
- Overlay window type is `TYPE_ACCESSIBILITY_OVERLAY`. Never request
  `SYSTEM_ALERT_WINDOW`.
- No root, Device Admin, analytics, ads or accounts.
- The internet is only for Unbutton's own updates, and only `update/GitHubReleases.kt` may
  open a connection. Send nothing about the user or phone, including in the User-Agent.
  Any other use needs the owner's approval and new policy text in `README.md` and setup.
- Install only Unbutton's own updates, only after the user taps Update, and never leave an
  APK file behind.
- Never bypass a PIN, pattern or password. Only request keyguard dismissal.
- Never imply the app can restart, power off or turn on the phone itself.
- Ask for optional access, such as Do Not Disturb, only when it is needed.
- Disable or hide wake methods the phone's hardware does not support.
- Listen to wake sensors only while the screen is off. Do not hold a wake lock to keep
  them working unless a phone proves to need it, and then show a battery warning.
- Never run bootloader commands. Never suggest unlocking the bootloader without
  warning that it wipes the phone.
- Code that can run before first unlock reads only device-protected storage.
- No Compose in `overlay/`, `service/`, `ui/` or `wake/`.
- Colors are defined only in `res/values/colors.xml`, by role. No color values in
  layouts, drawables or Kotlin. Icons drawn in white are tinted in code. The website
  copies the brand and panel colors in `site/src/styles/global.css`, so change both.
- Animation durations and easing come from `ui/Motion.kt`.
- `WaveDetector`, `BatteryAlertPolicy`, `UpdatePolicy`, `StreamSelector` and `HandleSnap` stay
  free of Android framework types and take time as a parameter, so they run as
  plain JVM unit tests.

## Working rules

- Ask before adding a dependency, committing or pushing. The project is
  `GPL-3.0-only`, so anything shipped in the app must be compatible with it.
- Never commit keystores, tokens or `local.properties`. Never read, print, move or
  copy anything in `~/.android/keystores/`.
- Ask before starting a GitHub workflow, creating or publishing a release, pushing a
  tag, or changing signing. See `docs/RELEASING.md`.
- Add user-visible changes to `CHANGELOG.md` under `## [Unreleased]`.
- Follow the order in `docs/ROADMAP.md` and update it with each change.
- Commits have no co-author or tool attribution lines, and use an author email the
  owner has approved for public history.
- Run unit tests, lint and a debug build after each stage.
- Verify uncertain platform behavior against current Android docs, then on the
  device. Record results in `docs/ARCHITECTURE.md`.
- Report anything that failed or was not tested.
- Other volume and lock apps are references for behavior only. Do not decompile them or
  copy their code, assets or branding.
- UI: Material Design 3 (Expressive) is the core. The `emil-design-eng` and
  `apple-design` skills add polish on top: press feedback, motion, dragging.
  Dark, high contrast, 48dp minimum targets, TalkBack, large fonts, reduced motion.
- After changing the logo or brand colors, run `python3 tools/logo.py`.
- Never write the owner's personal details or phone model in code, docs, commits
  or published pages. Say "the test phone".
- ASCII punctuation only. No em dashes.

## Agent skills

Skills in `.agents/skills/` are copies from other projects. They are not part of the app.
`.claude/` is local and never committed.

From https://github.com/android/skills (Apache-2.0, commit `c3391a1`):

| Skill | Use it for |
|---|---|
| `android-cli` | Running the app, screenshots, screen layout, official Android docs |
| `android-profiler` | Memory, battery, wake lock and jank measurements |
| `android-intent-security` | Reviewing exported components, intents and `PendingIntent`s |

From https://github.com/emilkowalski/skills (MIT, commit `82d613b`):

| Skill | Use it for |
|---|---|
| `emil-design-eng` | UI polish: press feedback, motion and component details |
| `apple-design` | Gestures, dragging, springs and interruptible motion |
| `animation-performance` | Janky or slow web animations in `site/` |
| `animate-expo` | React Native and Expo only, so it does not apply to this app |

- This file wins over a skill, especially on dependencies, SDK downloads and phone safety.
- Ask before installing the `android` command or any other tool a skill needs.
- Do not edit the copies. To update, replace all skills from the same source using one
  upstream commit, keep `LICENSE.txt` in each, and change the commit above.

## Phone safety (test phone over wireless adb)

Other sessions may share the phone. Reading state is fine, and so is installing
our own debug build. Do not restart the phone, kill the adb server, uninstall
apps or change other apps' settings. Ask before anything that interrupts the
screen.
