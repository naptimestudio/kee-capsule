package io.github.capsuleentropy.keecapsule.ui.applock

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.capsuleentropy.keecapsule.data.util.AppLockPreferences
import io.github.capsuleentropy.keecapsule.data.util.AppPreferences
import io.github.capsuleentropy.keecapsule.data.util.AutoLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface PinCheck {
    data object Correct : PinCheck

    class Wrong(val waitMs: Long) : PinCheck

    class Waiting(val waitMs: Long) : PinCheck
}

internal class AppLockViewModel(application: Application) : AndroidViewModel(application) {
    private val _locked = MutableStateFlow(AppLockPreferences.isEnabled(application))
    val locked: StateFlow<Boolean> = _locked

    private var backgroundedAt: Long? = null
    private var leftForHold = false

    /**
     * Set while one of the app's file or photo pickers is open: coming back from it must not lock
     * the app or the vault, even with "Lock after: Immediately", but the user may wander off from
     * there. Cleared by the picker's result, not on return to the app: a photo picker that leaves the
     * app visible behind it is still open then, and the user may leave again from it.
     */
    var holdLock = false

    fun onAppBackgrounded(now: Long) {
        backgroundedAt = now
        leftForHold = holdLock
    }

    fun onAppForegrounded(now: Long) {
        val delayMs = AutoLock.delayFor(AppPreferences.lockDelay(getApplication()).millis, leftForHold)
        if (AppLockPreferences.isEnabled(getApplication()) && AutoLock.isDue(backgroundedAt, now, delayMs)) {
            _locked.value = true
        }
        backgroundedAt = null
        leftForHold = false
    }

    private fun unlock() {
        _locked.value = false
    }

    fun remainingWaitMs(): Long = AppLockPreferences.remainingWaitMs(getApplication())

    fun checkPin(pin: CharArray, unlockOnSuccess: Boolean, onResult: (PinCheck) -> Unit) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val wait = AppLockPreferences.remainingWaitMs(context)
                when {
                    wait > 0 -> {
                        pin.fill('\u0000')
                        PinCheck.Waiting(wait)
                    }

                    AppLockPreferences.verifyPin(context, pin) -> {
                        AppLockPreferences.recordSuccess(context)
                        PinCheck.Correct
                    }

                    else -> {
                        AppLockPreferences.recordFailure(context)
                        PinCheck.Wrong(AppLockPreferences.remainingWaitMs(context))
                    }
                }
            }
            if (result is PinCheck.Correct && unlockOnSuccess) unlock()
            onResult(result)
        }
    }

    fun savePin(pin: CharArray, onDone: (saved: Boolean) -> Unit) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val saved = withContext(Dispatchers.Default) { AppLockPreferences.setPin(context, pin) }
            onDone(saved)
        }
    }
}
