package remex.stdlib

// Kotlin's NoWhenBranchMatchedException, on the platforms where Kotlin gives it. Its common
// declaration is on its way out of the standard library, and Native and Wasm keep it internal.

/**
 * Whether the throwable is Kotlin's `NoWhenBranchMatchedException`. Never where Kotlin hides it.
 */
internal expect fun kotlin.Throwable.isNoWhenBranchMatched(): Boolean

/**
 * Creates Kotlin's `NoWhenBranchMatchedException`, or a `RuntimeException` where Kotlin hides it.
 */
internal expect fun noWhenBranchMatched(
    message: String?,
    cause: kotlin.Throwable?
): kotlin.RuntimeException
