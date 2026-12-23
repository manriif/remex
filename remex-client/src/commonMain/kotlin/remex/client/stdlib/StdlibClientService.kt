package remex.client.stdlib

import remex.annotation.ClientService
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.reference.BooleanReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference
import remex.stdlib.StdlibFaults
import remex.stdlib.StdlibService
import remex.client.stdlib.dsl.IllegalArgumentException as IllegalArgumentFault
import remex.client.stdlib.dsl.IllegalStateException as IllegalStateFault

/**
 * The client side of the standard library, which every client environment holds, so programs call
 * the functions of the stdlib like those of any service.
 *
 * It writes the inline functions of [remex.stdlib.StdlibService] with the program DSL.
 */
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
        For(Literal(0).RangeUntil(value)) { _, index ->
            action(index)
        }
    }
}
