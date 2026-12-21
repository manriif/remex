package remex.stdlib

internal actual fun kotlin.Throwable.isNoWhenBranchMatched(): Boolean = false

internal actual fun noWhenBranchMatched(
    message: String?,
    cause: kotlin.Throwable?
): kotlin.RuntimeException = kotlin.RuntimeException(message, cause)
