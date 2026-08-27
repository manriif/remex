package shuttle.bytecode

internal class InvalidBytecodeException(message: String, cause: Throwable):
    RuntimeException(message, cause)