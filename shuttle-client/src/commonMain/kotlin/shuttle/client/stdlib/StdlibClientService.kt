package shuttle.client.stdlib

import shuttle.annotation.ClientService
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference
import shuttle.stdlib.StdlibFaults
import shuttle.stdlib.StdlibService
import shuttle.client.stdlib.dsl.IllegalArgumentException as IllegalArgumentFault
import shuttle.client.stdlib.dsl.IllegalStateException as IllegalStateFault

@ClientService(StdlibService::class)
public class StdlibClientService :
    StdlibFaults,
    ArrayFunctions,
    MapFunctions,
    StringFunctions,
    ComparatorFunctions {

    ///////////////////////////////////////////////////////////////////////////
    // Preconditions
    ///////////////////////////////////////////////////////////////////////////

    context(provider: Provider)
    override fun <R> BlockScope<R>.require(value: BooleanReference) {
        require(value) { Literal("Failed requirement.") }
    }

    // The message is built only when the condition fails.
    context(provider: Provider)
    override fun <R> BlockScope<R>.require(
        value: BooleanReference,
        lazyMessage: BlockScope<R>.() -> StringReference
    ) {
        If(value.Not()) { Throw(IllegalArgumentFault(lazyMessage())) }
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.check(value: BooleanReference) {
        check(value) { Literal("Check failed.") }
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.check(
        value: BooleanReference,
        lazyMessage: BlockScope<R>.() -> StringReference
    ) {
        If(value.Not()) { Throw(IllegalStateFault(lazyMessage())) }
    }

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.requireNotNull(value: OptionalReference<T>): T =
        requireNotNull(value) { Literal("Required value was null.") }

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.requireNotNull(
        value: OptionalReference<T>,
        lazyMessage: BlockScope<R>.() -> StringReference
    ): T {
        If(value.IsNull()) { Throw(IllegalArgumentFault(lazyMessage())) }
        return value.OrThrow()
    }

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.checkNotNull(value: OptionalReference<T>): T =
        checkNotNull(value) { Literal("Required value was null.") }

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.checkNotNull(
        value: OptionalReference<T>,
        lazyMessage: BlockScope<R>.() -> StringReference
    ): T {
        If(value.IsNull()) { Throw(IllegalStateFault(lazyMessage())) }
        return value.OrThrow()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loops
    ///////////////////////////////////////////////////////////////////////////

    context(provider: Provider)
    override fun <R> BlockScope<R>.repeat(
        value: IntReference,
        action: @BlockDsl (BlockScope<R>.(input: IntReference) -> Unit)
    ) {
        For(Literal(0).RangeUntil(value)) { _, index -> action(index) }
    }
}
