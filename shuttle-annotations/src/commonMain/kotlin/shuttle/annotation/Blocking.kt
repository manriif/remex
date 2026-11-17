package shuttle.annotation

// A server service, or one of its functions, whose functions block the thread calling them.
// Shuttle runs them on the blocking dispatcher of the server, so their program keeps running
// meanwhile. A suspend function chooses its own context, like in Kotlin.
// Cancelling the program waits until a blocking call returns, like Kotlin's withContext. An
// interruptible one has its thread interrupted, like Kotlin's runInterruptible, on the JVM and
// Android, where threads can be. The annotation of a function wins over the one of its service.
@Target(CLASS, FUNCTION)
@Retention(BINARY)
public annotation class Blocking(val interruptible: Boolean = false)
