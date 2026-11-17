package shuttle.client.stdlib

import shuttle.annotation.ClientService
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.stdlib.dsl.Drop
import shuttle.client.stdlib.dsl.Take
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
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

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    context(provider: Provider)
    override fun <R> BlockScope<R>.any(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver, predicate) GreaterThanOrEqual Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.all(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver) { predicate(it).Not() } LessThan Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.none(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(receiver, predicate) LessThan Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.count(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var count by 0

        forEach(receiver) { If(predicate(it)) { count += Literal(1) } }
        return count
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.indexOfFirst(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.indexOfLast(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For((receiver.Length - Literal(1)) DownTo Literal(0)) { control, index ->
            If(predicate(receiver[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.filter(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var filtered by ""

        forEach(receiver) { If(predicate(it)) { filtered += it } }
        return filtered
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.filterNot(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference = filter(receiver) { predicate(it).Not() }

    context(provider: Provider)
    override fun <R> BlockScope<R>.takeWhile(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var taken by receiver

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index]).Not()) {
                taken = receiver.Take(index)
                control.Break()
            }
        }

        return taken
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.dropWhile(
        receiver: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var rest by ""

        For(Literal(0) ..< receiver.Length) { control, index ->
            If(predicate(receiver[index]).Not()) {
                rest = receiver.Drop(index)
                control.Break()
            }
        }

        return rest
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.forEach(
        receiver: StringReference,
        action: BlockScope<R>.(CharReference) -> Unit
    ) {
        For(Literal(0) ..< receiver.Length) { _, index -> action(receiver[index]) }
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.forEachIndexed(
        receiver: StringReference,
        action: BlockScope<R>.(index: IntReference, value: CharReference) -> Unit
    ) {
        For(Literal(0) ..< receiver.Length) { _, index -> action(index, receiver[index]) }
    }
}
