package remex.server.function

import remex.annotation.RemexGeneratedApi

// Runs the implementation of a blocking function off the program thread, the program running
// meanwhile.
@RemexGeneratedApi
public interface BlockingCall {

    public suspend fun <T> run(interruptible: Boolean, implementation: () -> T): T
}
