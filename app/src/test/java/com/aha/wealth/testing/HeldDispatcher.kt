package com.aha.wealth.testing

import kotlinx.coroutines.CoroutineDispatcher
import java.lang.Runnable
import kotlin.coroutines.CoroutineContext

/**
 * Stands in for the background dispatcher: work sent to it waits until [runAll], so a test can see that the work
 * left the caller's dispatcher (C11 of F-016).
 */
class HeldDispatcher : CoroutineDispatcher() {
    private val queue = ArrayDeque<Runnable>()

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        queue += block
    }

    fun runAll() {
        while (queue.isNotEmpty()) queue.removeFirst().run()
    }
}
