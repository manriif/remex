@file:Suppress("FunctionName")

package shuttle.client.service.dsl

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.service.CoreClientService

// Kotlin's preconditions, throwing the core faults with Kotlin's messages.
// The message is built only when the condition fails.

context(provider: CoreClientService.Provider, scope: BlockScope<R>)
public fun <R> Require(
    value: Condition,
    lazyMessage: @BlockDsl BlockScope<R>.() -> StringReference = { Literal("Failed requirement.") }
) {
    scope.If(value.Not()) { Throw(IllegalArgumentException(lazyMessage())) }
}

context(provider: CoreClientService.Provider, scope: BlockScope<R>)
public fun <R> Check(
    value: Condition,
    lazyMessage: @BlockDsl BlockScope<R>.() -> StringReference = { Literal("Check failed.") }
) {
    scope.If(value.Not()) { Throw(IllegalStateException(lazyMessage())) }
}

context(provider: CoreClientService.Provider, scope: BlockScope<R>)
public fun <R, T : BuiltinReference<T>> RequireNotNull(
    value: OptionalReference<T>,
    lazyMessage: @BlockDsl BlockScope<R>.() -> StringReference = {
        Literal("Required value was null.")
    }
): T {
    scope.If(value.IsNull()) { Throw(IllegalArgumentException(lazyMessage())) }
    return value.OrThrow()
}

context(provider: CoreClientService.Provider, scope: BlockScope<R>)
public fun <R, T : BuiltinReference<T>> CheckNotNull(
    value: OptionalReference<T>,
    lazyMessage: @BlockDsl BlockScope<R>.() -> StringReference = {
        Literal("Required value was null.")
    }
): T {
    scope.If(value.IsNull()) { Throw(IllegalStateException(lazyMessage())) }
    return value.OrThrow()
}
