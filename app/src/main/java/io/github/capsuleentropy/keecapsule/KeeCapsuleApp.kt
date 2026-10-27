package io.github.capsuleentropy.keecapsule

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import io.github.capsuleentropy.keecapsule.data.util.AppPreferences

class KeeCapsuleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Before any window is drawn, so the first frame already has the chosen theme.
        AppCompatDelegate.setDefaultNightMode(AppPreferences.themeMode(this).nightMode)
    }
}
