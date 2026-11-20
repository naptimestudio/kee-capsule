package io.github.capsuleentropy.keecapsule.data.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs saves one at a time, in the order they were queued, so each starts from the result of the one
 * before. Call [launch] from the main thread only. [onBusyChange] gets true when the first save is
 * queued and false when the last one ends.
 */
class SaveQueue(private val onBusyChange: (Boolean) -> Unit) {
    private val lock = Mutex()
    private var pending = 0

    /** Queues [block] in [scope]. Once running it finishes even if [scope] is cancelled, e.g. the app closing. */
    fun launch(scope: CoroutineScope, block: suspend () -> Unit): Job {
        if (pending++ == 0) onBusyChange(true)
        return scope.launch {
            try {
                withContext(NonCancellable) { lock.withLock { block() } }
            } finally {
                if (--pending == 0) onBusyChange(false)
            }
        }
    }

    /** Runs [block] after every save already queued, holding back later ones. Not a save itself; any thread. */
    suspend fun <T> afterQueued(block: suspend () -> T): T = lock.withLock { block() }
}
