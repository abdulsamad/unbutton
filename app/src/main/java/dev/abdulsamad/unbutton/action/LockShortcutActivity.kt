package dev.abdulsamad.unbutton.action

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import dev.abdulsamad.unbutton.MainActivity

/** Invisible target of the launcher shortcut. Opens the app if locking is not set up. */
class LockShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!DeviceActions.lock()) startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
