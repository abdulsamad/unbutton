package dev.abdulsamad.unbutton.wake

import android.app.Activity
import android.app.KeyguardManager
import android.os.Bundle

/**
 * Turns the screen on through its manifest attributes, asks for keyguard
 * dismissal, then finishes. Never bypasses a PIN, pattern or password.
 */
class WakeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WakeLog.add(this, "Wake screen opened")
    }

    override fun onResume() {
        super.onResume()
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard.isKeyguardLocked) {
            keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = finish()
                override fun onDismissCancelled() = finish()
                override fun onDismissError() = finish()
            })
        } else {
            // Stay long enough for the screen to turn on.
            window.decorView.postDelayed(::finish, 500)
        }
    }
}
