package remex.server.interpreter

/**
 * The bytecode breaks a contract of the instruction set: a wrong type, a missing local, an unknown
 * function. Programs cannot catch it, the invocation crashes.
 */
internal class InvalidBytecode(message: String) : Exception(message) {

    /**
     * The frames of the instruction that broke it, innermost first, when a task ran it.
     */
    var frames: List<Int> = emptyList()
        private set

    fun raisedAt(frames: List<Int>) {
        if (this.frames.isEmpty()) {
            this.frames = frames
        }
    }
}

internal fun invalid(message: String): Nothing = throw InvalidBytecode(message)
