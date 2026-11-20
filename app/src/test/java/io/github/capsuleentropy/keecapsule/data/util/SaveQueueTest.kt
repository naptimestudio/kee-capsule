package io.github.capsuleentropy.keecapsule.data.util

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class SaveQueueTest {
    private val busyChanges = mutableListOf<Boolean>()
    private val queue = SaveQueue { busyChanges += it }

    private fun CoroutineScope.save(block: suspend () -> Unit): Job = queue.launch(this, block)

    @Test
    fun `a save started during another starts from its result`() = runBlocking {
        var database = listOf("a", "b", "c")
        val firstWriting = CompletableDeferred<Unit>()

        val first = save {
            val updated = database - "a"
            firstWriting.await()
            database = updated
        }
        val second = save { database = database - "b" }
        yield()
        firstWriting.complete(Unit)
        first.join()
        second.join()

        assertEquals(listOf("c"), database)
    }

    @Test
    fun `two saves never run at the same time`() = runBlocking {
        var running = 0
        var mostAtOnce = 0
        val jobs = List(3) {
            save {
                running++
                mostAtOnce = maxOf(mostAtOnce, running)
                yield()
                running--
            }
        }
        jobs.forEach { it.join() }

        assertEquals(1, mostAtOnce)
    }

    @Test
    fun `stays busy until the last queued save has finished`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val first = save { }
        val second = save { gate.await() }
        first.join()

        assertEquals(listOf(true), busyChanges)

        gate.complete(Unit)
        second.join()

        assertEquals(listOf(true, false), busyChanges)
    }

    @Test
    fun `a failed save does not stop the next one`() = runBlocking {
        val failing =
            CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
        var ran = false

        val first = failing.save { error("The write failed") }
        val second = save { ran = true }
        first.join()
        second.join()

        assertEquals(true, ran)
        assertEquals(listOf(true, false), busyChanges)
    }

    @Test
    fun `a queued save still runs when its scope is cancelled`() = runBlocking {
        val closing = CoroutineScope(coroutineContext.minusKey(Job) + Job())
        val gate = CompletableDeferred<Unit>()
        var ran = false

        closing.save { gate.await() }
        val second = closing.save { ran = true }
        yield()
        closing.cancel()
        gate.complete(Unit)
        second.join()

        assertEquals(true, ran)
    }

    @Test
    fun `work after the queue waits for every save queued before it`() = runBlocking {
        val order = mutableListOf<String>()
        val gate = CompletableDeferred<Unit>()

        save {
            gate.await()
            order += "first save"
        }
        save { order += "second save" }
        val opening = async { queue.afterQueued { order += "open" } }
        yield()
        gate.complete(Unit)
        opening.await()

        assertEquals(listOf("first save", "second save", "open"), order)
    }

    @Test
    fun `reports idle once, after the last save`() = runBlocking {
        save { }.join()
        save { }.join()
        val a = save { }
        val b = save { }
        a.join()
        b.join()

        assertEquals(listOf(true, false, true, false, true, false), busyChanges)
    }
}
