package shuttle.internal.bytecode

internal class InvalidBytecodeException(message: String, cause: Throwable):
    RuntimeException(message, cause)