package shuttle.client.stdlib

import shuttle.client.compiler.block.compareKeys
import shuttle.client.compiler.reference.ComparatorKey.Comparison
import shuttle.client.compiler.reference.ComparatorKey.Selector
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.ComparatorReference
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference
import shuttle.reference.TypedReference

// The comparators of the stdlib, like those of kotlin.comparisons, made of the keys their
// selectors give, or of their own comparisons.
public interface ComparatorFunctions : StdlibClientServiceInlines {

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareBy(
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(listOf(Selector(selector, false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareBy(
        selectors: Array<out BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>>
    ): ComparatorReference<T> = ComparatorReference(selectors.map { Selector(it, false) })

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.compareByDescending(
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(listOf(Selector(selector, true)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenBy(
        receiver: ComparatorReference<T>,
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + Selector(selector, false))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenByDescending(
        receiver: ComparatorReference<T>,
        selector: BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + Selector(selector, true))

    // Breaks the ties of the comparator with the other one.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.then(
        receiver: ComparatorReference<T>,
        comparator: ComparatorReference<T>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys + comparator.keys)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.thenDescending(
        receiver: ComparatorReference<T>,
        comparator: ComparatorReference<T>
    ): ComparatorReference<T> =
        ComparatorReference(receiver.keys + comparator.keys.map { it.reversed() })

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.reversed(
        receiver: ComparatorReference<T>
    ): ComparatorReference<T> = ComparatorReference(receiver.keys.map { it.reversed() })

    // Each value is its own key, its own optional too.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.naturalOrder():
        ComparatorReference<T> = ComparatorReference(listOf(Selector(ownKey(), false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.reverseOrder():
        ComparatorReference<T> = ComparatorReference(listOf(Selector(ownKey(), true)))

    // Sorting with its own comparison compares the elements in the program.
    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.Comparator(
        comparison: BlockScope<*>.(T, T) -> IntReference
    ): ComparatorReference<T> = ComparatorReference(listOf(Comparison(comparison, false)))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.compareValues(
        a: OptionalReference<T>,
        b: OptionalReference<T>
    ): IntReference = compareKeys(a, b)
}

private fun <T : TypedReference<Comparable<*>>> ownKey():
    BlockScope<*>.(T) -> OptionalReference<TypedReference<Comparable<*>>> =
    { value -> OptionalReferenceImpl.present(value) }
