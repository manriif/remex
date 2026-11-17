package shuttle.server.function

import shuttle.annotation.ShuttleGeneratedApi

// Runs the implementation of a blocking function off the program thread, the program running
// meanwhile.
@ShuttleGeneratedApi
public interface BlockingCall {

    public suspend fun <T> run(interruptible: Boolean, implementation: () -> T): T
}
