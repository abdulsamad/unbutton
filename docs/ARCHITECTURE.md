# Architecture

## Test device (read over adb, 2026-12-26)

| Fact | Value | Effect on the design |
|---|---|---|
| Android | 13 (API 33), low-RAM build | Overlay must not need SYSTEM_ALERT_WINDOW |
| RAM | 3.9 GB total | More than the 2 GB class first assumed. Still keep the process small |
| Screen | 720x1600, density override 350 | About 329dp wide, so the panel must fit a narrow screen |
| Navigation | 3-button | Gesture navigation needs testing separately |
| Encryption | File-based | Direct boot applies |
| Proximity | On-change, wake-up | Should wake the CPU without a held wake lock |
| Accelerometer | Wake-up variant present | Shake is possible, at a battery cost |
| Significant motion, tilt | Wake-up | Candidates for pick up |
| Pick gesture | Listed, wake-up | Third-party access not confirmed |
| Fixed volume | `mUseFixedVolume=false` | Normal volume control works |

## Structure

One Gradle module and one process. Two long-lived components:

```
 handle/panel   lock tile   shortcut   app screens
       \            |           |          /
        +-----------+-----------+---------+
                         |
                   DeviceActions
                    /          \
 UnbuttonAccessibilityService   CameraManager (flashlight)
   owns overlay, global actions,
   battery alerts; starts/stops
                |
        WakeSensorService (only when a wake gesture is enabled)
                |
          WaveDetector -> WakeActivity (turns screen on)
```

- `UnbuttonAccessibilityService` is bound by the system and comes back after a
  restart, so it also restores the wake service. There is no boot receiver.
- `DeviceActions` calls the connected service. When the service is off, actions
  return false and the caller sends the user to setup.
- `VolumeController` wraps AudioManager and does not need the service.
- The panel uses Views, so Compose loads only when the app is opened.

## Decisions

### Turn the screen on with an activity, not a wake lock

`WakeActivity` uses `turnScreenOn` and `showWhenLocked`, asks for keyguard
dismissal, then finishes. `ACQUIRE_CAUSES_WAKEUP` is deprecated as of API 33,
and from Android 14 it needs the `TURN_SCREEN_ON` special access, documented as
intended for home automation apps. The attribute does not need it.

Tradeoff: this starts an activity from the background, which Android restricts.
An enabled accessibility service is expected to exempt us. The prototype must
prove it.

### specialUse foreground service

Apps targeting API 34 or higher must declare a type. `specialUse` covers uses
no other type fits and has no runtime prerequisite. A Play release would need
its justification reviewed.

### Device-protected settings

All settings use device-protected storage so controls work before first unlock.
They contain only preferences, never secrets.

### Setup screens

`screens/SetupActivity` is Compose and opens on first launch. Choices are saved only at
the end, so leaving early changes nothing. A broken power button turns on wave to wake
and the power warning. Setup never turns wave to wake off.

### Status

`SystemAccess` checks permissions and services twice a second while an app screen is
visible, because Android does not report these changes. Setup and the main screen share
it. If wave to wake is enabled but its service is not running, status shows a problem,
and Fix starts it again from the foreground, where Android allows it.

### Test wake

A test locks the phone and reports the first wave, or why the last try did not count.
The user may have no working power button, so a timer opens the wake screen after 20
seconds. Any screen-on cancels it. A partial wake lock keeps the timer running and is
held only during a test. An exact alarm is not used, because Android 13 requires a
special permission for it, even with a listener.

### Updates

Many users will not look for updates themselves, so the app does (owner's decision,
2026-12-27). This gave up the earlier rule of having no internet permission.

- A daily job asks GitHub at most once a week. It has no network condition, because that
  would need another permission. Without internet it tries again the next day.
- The check reads one redirect from `releases/latest`, not the GitHub API, which limits
  requests per IP address.
- The User-Agent is replaced, because Android's default names the phone model.
- The APK goes straight into a `PackageInstaller` session, so there is no file to delete.
  Android removes its copy when an install ends. Sessions cut off by a crash or an empty
  battery are removed when the app opens and by the daily job.
- Android checks the signature and package name, so the app does not repeat that.

Tradeoff: an accessibility app that can also install apps looks more suspicious to users
and scanners. The browser would avoid that permission, but leaves a file behind that
Unbutton cannot delete.

### Material 3 without the library

The panel follows Material 3 color roles, slider, icon button and shape rules, but
draws them with plain Views in `ui/`. Google's Material library would add weight to
the process that is always running. Colors are fixed brand colors in one file, not
wallpaper-based dynamic color, so the look is the same on every phone.

`LevelSlider` extends SeekBar and only replaces the drawing. Touch, keyboard and
TalkBack support come from Android.

### One overlay window at a time

The handle and the panel are separate small windows, and only one is shown. The
rest of the screen stays usable, and a touch outside the panel closes it. Neither
takes focus, so an open keyboard stays open.

`VolumeController` listens for `android.media.VOLUME_CHANGED_ACTION` to stay in
sync. Android has sent it for years, but it is not public API. If it disappeared,
sliders would refresh only when the panel opens or is used.

## Behavior rules

- Wave: uncovered to covered and back within 1500 ms, or 3000 ms with "Allow slower
  waves", which is off by default. It must end uncovered, so
  going into or coming out of a pocket does not count.
- Ignore gestures for 2 seconds after the screen turns off, and while the sensor
  stays covered.
- Sensors are registered on screen off and unregistered on screen on.
- Battery alerts: 20, 10 and 5 percent, once each per discharge cycle. Plugging in
  starts a new cycle and clears the alert. The last alert is saved, so a restarted
  process does not repeat it.
- The loud 5 percent alert plays the alarm sound at alarm volume through its
  notification channel, so it is heard when the ringer is silent.
- Panel closes on an outside tap or after 4 seconds idle. It waits longer if the
  user asked Android for more time, and stays open while TalkBack is on.
- Default slider: call, then ringing, then alarm, then media.
- A released handle goes to the edge it was heading for, so a flick crosses over.
- The handle and panel are hidden while a screenshot is taken.

## Risks

| Risk | Check or fallback |
|---|---|
| Proximity events stop in deep sleep | Prototype: 10 minutes locked and unplugged. Fallback is a partial wake lock plus a battery warning |
| Background activity start is blocked | Prototype. On API 33 the deprecated wake lock is a fallback |
| The phone maker's battery management kills the service | Status screen, battery optimization step, overnight test |
| Pocket wakes | Cover rule, sensitivity setting, 30-minute pocket test |
| Foreground service cannot start after a restart | Test on device. Restarting needs the owner's approval |
| Service not started before first unlock | Test on device, same approval |

## Prototype results (2026-12-26, Android 13 test phone, charging, adb connected)

| Check | Result |
|---|---|
| Lock from the app | Worked, 3 of 3 |
| Proximity sensor registers after screen off | Worked every time. Real waves are below |
| Wake activity turns the screen on, app just opened | Worked, 3 of 3 |
| Same from the home screen, 20 and 40 seconds locked | Worked, 2 of 2, so not only the grace period after an app is visible |
| Both services return after an app update | Worked, 1 of 1 |

The wakes above were triggered with the debug-only `DebugWakeReceiver`.

Real hand waves, short locks, no deep sleep: 5 of 7 waves were detected, and all
5 turned the screen on, within 0.5 seconds. Detected waves covered the sensor
for 0.5 to 1.1 seconds. The two misses:

- Covered for 1.6 seconds, just over the 1.5 second window.
- Covered for 2.3 seconds, starting inside the 2 second settle time.

12 minutes 46 seconds locked and unplugged: woke on the first wave. This does
not prove waking from deep sleep, because the phone never entered it.

Sensor wakeups, screen off, unplugged, wireless adb on, about 50 seconds each:

| Wave to wake | Sensor wakeups | Per second | Deep sleep |
|---|---|---|---|
| On | 312 | 6.2 | None |
| Off | 315 | 6.2 | None |

So the wakeups come from the phone's own software, not from Unbutton. System UI
holds a wake-up accelerometer all the time and is the likely source, which is not
proven. Short single runs, so overnight battery use still has to be measured.

With "Allow slower waves" on, short locks: 12 covers in 7 locks. All 6 that met the
rules turned the screen on, about 0.5 seconds after the hand left. Two of them, 1.6 and
2.4 seconds long, needed the slower setting. The other 6 were ignored as designed: 4
began within 2 seconds of the screen turning off, and 2 lasted 3.4 and 3.5 seconds.

Test wake screen: with no wave, the screen came back after 20 seconds and showed "No wave
noticed". Three waves woke the phone in about 0.4 seconds, and a 4.2 second cover showed
"Too slow". The "Too soon" and "screen stayed off" messages are unit tested only.

Still to test: a wave from deep sleep (this phone may never enter it), 9 of 10
tries after 10 minutes, a pocket, and a restart.

## Panel results (2026-12-26, Android 13 test phone)

Passed: opening, closing when idle and on an outside tap, volume up, down, slider
and mute, following a change made elsewhere, all five streams shown, flashlight,
power menu, screenshot, lock, dragging to the other edge, and landscape.

Not tested: gesture navigation, TalkBack, large fonts, the Do Not Disturb prompt,
a real call or alarm, "Hide on lock screen", the keyboard, and Android versions
other than 13.

## Battery results (2026-12-26, Android 13 test phone, faked levels)

Passed: no alert at 21 percent, one alert each at 20, 10 and 5, no repeat at 19,
alarm sound playing at 5, and plugging in clears the alert. The power button warning
shows in the panel, stays open long enough to read, and opens the power menu.

Not tested: a real discharge, the loud setting turned off, and alerts with the
screen off.

## Setup results (2026-12-26, Android 13 test phone, debug build)

Passed: Continue waits for a choice, access on and off both show correctly and update by
themselves, Back keeps the choice, nothing is saved before Finish, and setup opens once.

Not tested: refusing notifications, the buttons that open Android settings, large
fonts, TalkBack and the shrunk release build.

## Status screen results (2026-12-26, Android 13 test phone, debug build)

Passed: every setting saves, the wake service follows its switch, accessibility shows on
and off by itself, and Fix opens the accessibility and app info pages.

Not tested: the wake service "Not running" state, notifications turned off, large
fonts, TalkBack and the shrunk release build.

## Quick phone checks (2026-12-26, Android 13 test phone, debug build)

Passed: the tile and the launcher shortcut lock the phone. The main screen, test wake
screen and panel fit at font scale 1.3, and the test wake screen in landscape.

The test phone has no lock screen set. So waking and locking are not yet tested with a
swipe, PIN or pattern lock screen, and neither is "Hide on lock screen".

## More phone checks (2026-12-27, Android 13 test phone, debug build)

Passed:

- Setup and the rescue guide fit at font scale 1.3.
- The main screen and rescue guide fit in landscape.
- With gesture navigation on, the handle opens the panel and the panel clears the
  gesture bar. Swiping back from the edge next to the handle was not tried.
- At a faked 5 percent with the loud alert off, the normal battery alert was posted and
  no alarm sound played.

One night with wave to wake and slower waves on: the sensor stayed covered for 17.5
hours with no accidental wake. This is not a pocket test, because nothing moved over the
sensor. The battery went from 96 to 82 percent in 18 hours. There is no night with wave
to wake off to compare with. The phone spent about 13 seconds of that time in deep sleep,
which matches the earlier result that its own software keeps it awake.

## Update results (2026-12-27, Android 13 test phone, debug build)

Passed: the weekly job and Check now ask GitHub, which has no release yet. The update card,
the permission page, the message after a failed download, and Android's confirmation.
Cancelling leaves no install session, and one cut off by a stopped process is removed when
the app opens. The longer setup text fits at font scale 1.3.

After a cancelled update, the free space came back only when Android's own installer app
closed, which Android does when it needs memory. Unbutton held no files open.

Not finished: the install itself. Google Play Protect had not seen the app before and
offered only to send it to Google for a scan or not to install it. It was not sent. Users
may see the same question.

## Lock screen and restart results (2026-12-27, Android 13 test phone, debug build)

Passed, with a PIN set:

- 3 of 3 waves turned the screen on in about half a second, and Android asked for the PIN.
- "Hide on lock screen" hides the handle on the PIN screen, and it returns after unlocking.
- After a restart, both services were running about a second after the screen came on.
  Before the first unlock, the handle and panel worked, the panel locked the phone, and a
  wave woke it. The owner did not open the app.

Three other wakes, after covers of 0.5, 1.3 and 1.9 seconds, were followed by the screen
timing out unused. They may be a hand passing over a phone on a desk, which looks the same
as a wave. The cause is not known.

## Release build results (2026-12-27, Android 13 test phone, 0.1.0 draft)

Installing from the Files app was refused by Google Play Protect. Its log shows a REJECT, and
its own message window failed to open, so Android only said that the app was not installed.
This fits Google's documented block of apps with accessibility access from browsers,
messaging apps and file managers in select markets. Installing over adb worked.

The shrunk build passed setup, the panel, lock, wave to wake with a PIN set, and Check now,
with no crashes. It used about 61 MB (PSS) shortly after the app was open.

Android's accessibility shortcut turns the whole service off with one tap. Unbutton cannot
hide it, so setup and the status list warn about it, also while it is on. The warning reads
three secure settings that are not public API. If Android hides one, there is no warning
for that kind of shortcut. Asking for the accessibility button instead would stop the
switching off, but Android would then tie the service to that button and always show it.

## Not verified yet

- Whether Play Protect also blocks updates installed by Unbutton itself.
- A finished self-update on a phone, a download from a real release, and whether
  accessibility access stays on afterwards.
- Background activity start and foreground service start exemptions for an
  enabled accessibility service, on Android 13 and newer.
- Android 15+ limits on starting foreground services at boot, for `specialUse`.
- Whether apps can use the pick gesture sensor.
- Whether ring and notification volumes are linked on this phone.
- How much of the memory use comes from the Compose screens.

## Sources

- [PowerManager](https://developer.android.com/reference/kotlin/android/os/PowerManager.html)
- [Manifest.permission](https://developer.android.com/reference/android/Manifest.permission)
- [Foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Foreground service changes](https://developer.android.com/develop/background-work/services/fgs/changes)
- [AccessibilityService](https://developer.android.com/reference/kotlin/android/accessibilityservice/AccessibilityService)
