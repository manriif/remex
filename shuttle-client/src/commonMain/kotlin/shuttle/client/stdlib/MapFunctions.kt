package shuttle.client.stdlib

import shuttle.client.compiler.block.EMPTY
import shuttle.client.compiler.block.anyLoop
import shuttle.client.compiler.block.bestByLoop
import shuttle.client.compiler.block.countLoop
import shuttle.client.compiler.block.filterMapLoop
import shuttle.client.compiler.block.flatMapLoop
import shuttle.client.compiler.block.getOrElseLoop
import shuttle.client.compiler.block.mapKeysLoop
import shuttle.client.compiler.block.mapLoop
import shuttle.client.compiler.block.mapNotNullLoop
import shuttle.client.compiler.block.mapValuesLoop
import shuttle.client.compiler.block.required
import shuttle.client.compiler.reference.entryView
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.lookup
import shuttle.client.compiler.reference.pairs
import shuttle.client.compiler.reference.size
import shuttle.client.compiler.reference.textOf
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.OptionalReference
import shuttle.reference.PairReference
import shuttle.reference.TypedReference
import shuttle.client.stdlib.dsl.NoSuchElementException as NoSuchElementFault

// The map functions of the stdlib, like those of kotlin.collections, over the entries of a map.
public interface MapFunctions : StdlibClientServiceInlines {

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.forEach(
        receiver: MapReference<K, V>,
        action: BlockScope<Return>.(Map.Entry<K, V>) -> Unit
    ) {
        For(receiver) { _, entry -> action(entry) }
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R> BlockScope<Return>.map(
        receiver: MapReference<K, V>,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): ListReference<R> = mapLoop(receiver.impl.entryView, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R> BlockScope<Return>.mapNotNull(
        receiver: MapReference<K, V>,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> OptionalReference<R>
    ): ListReference<R> = mapNotNullLoop(receiver.impl.entryView, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R> BlockScope<Return>.mapValues(
        receiver: MapReference<K, V>,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): MapReference<K, R> = mapValuesLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R> BlockScope<Return>.mapKeys(
        receiver: MapReference<K, V>,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): MapReference<R, V> = mapKeysLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.filter(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): MapReference<K, V> = filterMapLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.filterNot(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): MapReference<K, V> = filterMapLoop(receiver) { entry -> predicate(entry).Not() }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.filterKeys(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(K) -> BooleanReference
    ): MapReference<K, V> = filterMapLoop(receiver) { entry -> predicate(entry.key) }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.filterValues(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(V) -> BooleanReference
    ): MapReference<K, V> = filterMapLoop(receiver) { entry -> predicate(entry.value) }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.any(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference = anyLoop(receiver.impl.entryView, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.all(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference = anyLoop(receiver.impl.entryView) { predicate(it).Not() }.Not()

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.none(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference = anyLoop(receiver.impl.entryView, predicate).Not()

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.count(
        receiver: MapReference<K, V>,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): IntReference = countLoop(receiver.impl.entryView, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxBy(
        receiver: MapReference<K, V>,
        selector: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): Map.Entry<K, V> =
        required(bestByLoop(receiver.impl.entryView, selector, max = true), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxByOrNull(
        receiver: MapReference<K, V>,
        selector: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): OptionalReference<Map.Entry<K, V>> =
        bestByLoop(receiver.impl.entryView, selector, max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R : TypedReference<Comparable<*>>> BlockScope<Return>.minBy(
        receiver: MapReference<K, V>,
        selector: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): Map.Entry<K, V> =
        required(bestByLoop(receiver.impl.entryView, selector, max = false), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R : TypedReference<Comparable<*>>> BlockScope<Return>.minByOrNull(
        receiver: MapReference<K, V>,
        selector: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): OptionalReference<Map.Entry<K, V>> =
        bestByLoop(receiver.impl.entryView, selector, max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.getOrElse(
        receiver: MapReference<K, V>,
        key: K,
        defaultValue: BlockScope<Return>.() -> V
    ): V = getOrElseLoop(receiver, key, put = null, defaultValue)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.getOrPut(
        receiver: MutableMapReference<K, V>,
        key: K,
        defaultValue: BlockScope<Return>.() -> V
    ): V = getOrElseLoop(receiver, key, put = receiver, defaultValue)

    // Like Kotlin, the message names the key.
    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.getValue(
        receiver: MapReference<K, V>,
        key: K
    ): V {
        val value by receiver.impl.lookup(key)

        If(value.IsNull()) {
            Throw(NoSuchElementFault(Literal("Key ") + textOf(key) + " is missing in the map."))
        }

        return value.OrThrow()
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, M> BlockScope<Return>.filterTo(
        receiver: MapReference<K, V>,
        destination: M,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): M where M : MutableMapReference<in K, in V> {
        For(receiver) { _, entry ->
            If(predicate(entry)) {
                destination[entry.key] = entry.value
            }
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, M> BlockScope<Return>.filterNotTo(
        receiver: MapReference<K, V>,
        destination: M,
        predicate: BlockScope<Return>.(Map.Entry<K, V>) -> BooleanReference
    ): M where M : MutableMapReference<in K, in V> =
        filterTo(receiver, destination) { entry -> predicate(entry).Not() }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R, C> BlockScope<Return>.mapTo(
        receiver: MapReference<K, V>,
        destination: C,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): C where C : MutableCollectionReference<in R> {
        For(receiver) { _, entry -> destination.Add(transform(entry)) }
        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R, C> BlockScope<Return>.mapNotNullTo(
        receiver: MapReference<K, V>,
        destination: C,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> OptionalReference<R>
    ): C where C : MutableCollectionReference<in R> {
        For(receiver) { _, entry ->
            val transformed by transform(entry)

            If(transformed.IsNotNull()) {
                destination.Add(transformed.OrThrow())
            }
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R, M> BlockScope<Return>.mapKeysTo(
        receiver: MapReference<K, V>,
        destination: M,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): M where M : MutableMapReference<in R, in V> {
        For(receiver) { _, entry -> destination[transform(entry)] = entry.value }
        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R, M> BlockScope<Return>.mapValuesTo(
        receiver: MapReference<K, V>,
        destination: M,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> R
    ): M where M : MutableMapReference<in K, in R> {
        For(receiver) { _, entry -> destination[entry.key] = transform(entry) }
        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.isNotEmpty(
        receiver: MapReference<K, V>
    ): BooleanReference = receiver.impl.size.impl.NotEquals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.toList(
        receiver: MapReference<K, V>
    ): ListReference<PairReference<K, V>> = receiver.impl.pairs()

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R> BlockScope<Return>.flatMap(
        receiver: MapReference<K, V>,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> CollectionReference<R>
    ): ListReference<R> = flatMapLoop(receiver.impl.entryView, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, R, C> BlockScope<Return>.flatMapTo(
        receiver: MapReference<K, V>,
        destination: C,
        transform: BlockScope<Return>.(Map.Entry<K, V>) -> CollectionReference<R>
    ): C where C : MutableCollectionReference<in R> {
        For(receiver) { _, entry ->
            For(transform(entry)) { _, element -> destination.Add(element) }
        }

        return destination
    }
}
