package remex.server.function

import remex.annotation.RemexGeneratedApi

/**
 * Runs the implementation of a blocking function off the program thread, while the program goes
 * on.
 */
@RemexGeneratedApi
public interface BlockingCall {

    /**
     * Runs [implementation] on the blocking dispatcher, and interrupts its thread on cancellation
     * when it is [interruptible].
     */
    public suspend fun <T> run(interruptible: Boolean, implementation: () -> T): T
}
