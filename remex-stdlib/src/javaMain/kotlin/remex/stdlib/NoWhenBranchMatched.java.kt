package remex.stdlib

internal actual fun kotlin.Throwable.isNoWhenBranchMatched(): Boolean =
    this is kotlin.NoWhenBranchMatchedException

internal actual fun noWhenBranchMatched(
    message: String?,
    cause: kotlin.Throwable?
): kotlin.RuntimeException = kotlin.NoWhenBranchMatchedException(message, cause)
