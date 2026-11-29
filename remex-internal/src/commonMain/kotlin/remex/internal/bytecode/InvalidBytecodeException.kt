package remex.internal.bytecode

/**
 * Thrown when a bytecode holds an instruction that cannot be decoded: an unknown one, one with an
 * invalid operand, or one that the bytes cut short.
 */
public class InvalidBytecodeException(message: String, cause: Throwable) :
    RuntimeException(message, cause)
