package dev.abdulsamad.unbutton.settings

import android.content.Context
import android.content.SharedPreferences
import dev.abdulsamad.unbutton.power.BatteryAlertPolicy

/** Settings in device-protected storage, readable before the first unlock. Never store secrets here. */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context
        .createDeviceProtectedStorageContext()
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    var setupDone: Boolean
        get() = prefs.getBoolean("setup_done", false)
        set(value) = prefs.edit().putBoolean("setup_done", value).apply()

    var waveEnabled: Boolean
        get() = prefs.getBoolean("wave_enabled", false)
        set(value) = prefs.edit().putBoolean("wave_enabled", value).apply()

    var slowWaves: Boolean
        get() = prefs.getBoolean("slow_waves", false)
        set(value) = prefs.edit().putBoolean("slow_waves", value).apply()

    var handleEnabled: Boolean
        get() = prefs.getBoolean("handle_enabled", true)
        set(value) = prefs.edit().putBoolean("handle_enabled", value).apply()

    var hideOnLockScreen: Boolean
        get() = prefs.getBoolean("hide_on_lock_screen", false)
        set(value) = prefs.edit().putBoolean("hide_on_lock_screen", value).apply()

    /** 0 small, 1 medium, 2 large. */
    var handleSize: Int
        get() = prefs.getInt("handle_size", 1)
        set(value) = prefs.edit().putInt("handle_size", value).apply()

    /** Percent, 20 to 100. */
    var handleOpacity: Int
        get() = prefs.getInt("handle_opacity", 70)
        set(value) = prefs.edit().putInt("handle_opacity", value).apply()

    var handleOnRight: Boolean
        get() = prefs.getBoolean("handle_on_right", true)
        set(value) = prefs.edit().putBoolean("handle_on_right", value).apply()

    /** Height on the screen, from 0 at the top to 1 at the bottom. */
    var handlePosition: Float
        get() = prefs.getFloat("handle_position", 0.4f)
        set(value) = prefs.edit().putFloat("handle_position", value).apply()

    var powerButtonBroken: Boolean
        get() = prefs.getBoolean("power_button_broken", false)
        set(value) = prefs.edit().putBoolean("power_button_broken", value).apply()

    var loudCriticalAlert: Boolean
        get() = prefs.getBoolean("loud_critical_alert", true)
        set(value) = prefs.edit().putBoolean("loud_critical_alert", value).apply()

    var updateChecks: Boolean
        get() = prefs.getBoolean("update_checks", true)
        set(value) = prefs.edit().putBoolean("update_checks", value).apply()

    /** Wall clock time in milliseconds, or 0 before the first one. */
    var lastUpdateCheck: Long
        get() = prefs.getLong("last_update_check", 0)
        set(value) = prefs.edit().putLong("last_update_check", value).apply()

    /** The newest version on GitHub at the last check, or empty. */
    var latestVersion: String
        get() = prefs.getString("latest_version", null).orEmpty()
        set(value) = prefs.edit().putString("latest_version", value).apply()

    /** See [BatteryAlertPolicy.lastAlert]. */
    var lastBatteryAlert: Int
        get() = prefs.getInt("last_battery_alert", BatteryAlertPolicy.NONE)
        set(value) = prefs.edit().putInt("last_battery_alert", value).apply()
}
