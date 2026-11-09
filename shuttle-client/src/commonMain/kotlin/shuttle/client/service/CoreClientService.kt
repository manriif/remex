package shuttle.client.service

import shuttle.annotation.ClientService
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.service.dsl.Drop
import shuttle.client.service.dsl.IllegalArgumentException as IllegalArgumentFault
import shuttle.client.service.dsl.IllegalStateException as IllegalStateFault
import shuttle.client.service.dsl.Take
import shuttle.service.CoreFaults
import shuttle.service.CoreService
import shuttle.reference.OptionalReference
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference

@ClientService(CoreService::class)
public abstract class CoreClientService : CoreFaults {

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
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(value, predicate) GreaterThanOrEqual Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.all(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(value) { predicate(it).Not() } LessThan Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.none(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): BooleanReference = indexOfFirst(value, predicate) LessThan Literal(0)

    context(provider: Provider)
    override fun <R> BlockScope<R>.count(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var count by 0

        forEach(value) { If(predicate(it)) { count += Literal(1) } }
        return count
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.indexOfFirst(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For(Literal(0) ..< value.Length) { control, index ->
            If(predicate(value[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.indexOfLast(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): IntReference {
        var found by -1

        For((value.Length - Literal(1)) DownTo Literal(0)) { control, index ->
            If(predicate(value[index])) {
                found = index
                control.Break()
            }
        }

        return found
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.filter(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var filtered by ""

        forEach(value) { If(predicate(it)) { filtered += it } }
        return filtered
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.filterNot(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference = filter(value) { predicate(it).Not() }

    context(provider: Provider)
    override fun <R> BlockScope<R>.takeWhile(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var taken by value

        For(Literal(0) ..< value.Length) { control, index ->
            If(predicate(value[index]).Not()) {
                taken = value.Take(index)
                control.Break()
            }
        }

        return taken
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.dropWhile(
        value: StringReference,
        predicate: BlockScope<R>.(CharReference) -> BooleanReference
    ): StringReference {
        var rest by ""

        For(Literal(0) ..< value.Length) { control, index ->
            If(predicate(value[index]).Not()) {
                rest = value.Drop(index)
                control.Break()
            }
        }

        return rest
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.forEach(
        value: StringReference,
        action: BlockScope<R>.(CharReference) -> Unit
    ) {
        For(Literal(0) ..< value.Length) { _, index -> action(value[index]) }
    }

    context(provider: Provider)
    override fun <R> BlockScope<R>.forEachIndexed(
        value: StringReference,
        action: BlockScope<R>.(index: IntReference, value: CharReference) -> Unit
    ) {
        For(Literal(0) ..< value.Length) { _, index -> action(index, value[index]) }
    }
}
