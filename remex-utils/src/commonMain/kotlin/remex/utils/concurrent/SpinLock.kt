package remex.utils.concurrent

import kotlin.concurrent.atomics.AtomicBoolean

/**
 * A lock held for a few instructions that never suspend, like a lookup in a map. A thread finding
 * it held spins until it is free, which costs less than suspending for so short a wait. It is not
 * reentrant.
 */
public class SpinLock {

    @PublishedApi
    internal val held: AtomicBoolean = AtomicBoolean(false)

    /**
     * Runs [block] while holding the lock, which it releases after the block whatever happens.
     */
    @IgnorableReturnValue
    public inline fun <T> withLock(block: () -> T): T {
        while (!held.compareAndSet(expectedValue = false, newValue = true)) {
            // Another thread holds it for a few instructions.
        }

        try {
            return block()
        } finally {
            held.store(false)
        }
    }
}
