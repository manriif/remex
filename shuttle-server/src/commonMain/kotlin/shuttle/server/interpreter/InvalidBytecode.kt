package shuttle.server.interpreter

// The bytecode breaks a contract of the instruction set: a wrong type, a missing local, an unknown
// function. Programs cannot catch it, the invocation crashes.
internal class InvalidBytecode(message: String) : Exception(message)

internal fun invalid(message: String): Nothing = throw InvalidBytecode(message)
