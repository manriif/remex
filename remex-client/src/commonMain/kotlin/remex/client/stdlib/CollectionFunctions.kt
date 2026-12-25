/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.stdlib

import remex.client.compiler.block.EMPTY
import remex.client.compiler.block.NO_MATCH
import remex.client.compiler.block.anyLoop
import remex.client.compiler.block.associateLoop
import remex.client.compiler.block.bestByLoop
import remex.client.compiler.block.bestOfLoop
import remex.client.compiler.block.bestOrNull
import remex.client.compiler.block.bestWithOrNullLoop
import remex.client.compiler.block.countLoop
import remex.client.compiler.block.distinctByLoop
import remex.client.compiler.block.dropWhileLoop
import remex.client.compiler.block.filterIndexedLoop
import remex.client.compiler.block.filterLoop
import remex.client.compiler.block.findLastLoop
import remex.client.compiler.block.findLoop
import remex.client.compiler.block.flatMapLoop
import remex.client.compiler.block.foldLoop
import remex.client.compiler.block.forEachIndexedLoop
import remex.client.compiler.block.getOrElseLoop
import remex.client.compiler.block.groupByLoop
import remex.client.compiler.block.indexOfLoop
import remex.client.compiler.block.mapIndexedLoop
import remex.client.compiler.block.mapLoop
import remex.client.compiler.block.mapNotNullLoop
import remex.client.compiler.block.partitionLoop
import remex.client.compiler.block.reduceLoop
import remex.client.compiler.block.reduceOrNullLoop
import remex.client.compiler.block.required
import remex.client.compiler.block.sortedByLoop
import remex.client.compiler.block.sortedWithLoop
import remex.client.compiler.block.takeWhileLoop
import remex.client.compiler.block.textsLoop
import remex.client.compiler.reference.PairReferenceImpl
import remex.client.compiler.reference.chunked
import remex.client.compiler.reference.copy
import remex.client.compiler.reference.distinct
import remex.client.compiler.reference.drop
import remex.client.compiler.reference.dropLast
import remex.client.compiler.reference.emptied
import remex.client.compiler.reference.first
import remex.client.compiler.reference.firstOrNull
import remex.client.compiler.reference.getOrNull
import remex.client.compiler.reference.holdsBuiltins
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.intersect
import remex.client.compiler.reference.joinToString
import remex.client.compiler.reference.last
import remex.client.compiler.reference.lastOrNull
import remex.client.compiler.reference.random
import remex.client.compiler.reference.reversed
import remex.client.compiler.reference.shuffled
import remex.client.compiler.reference.size
import remex.client.compiler.reference.sorted
import remex.client.compiler.reference.subtract
import remex.client.compiler.reference.sum
import remex.client.compiler.reference.take
import remex.client.compiler.reference.takeLast
import remex.client.compiler.reference.textOf
import remex.client.compiler.reference.toMap
import remex.client.compiler.reference.toSet
import remex.client.compiler.reference.unionOf
import remex.client.compiler.reference.windowed
import remex.client.compiler.reference.zip
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.ComparatorReference
import remex.client.dsl.reference.MutableCollectionReference
import remex.client.dsl.reference.MutableListReference
import remex.client.dsl.reference.MutableMapReference
import remex.reference.BooleanReference
import remex.reference.ByteReference
import remex.reference.CollectionReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.LongReference
import remex.reference.MapReference
import remex.reference.NumberReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.reference.TypedReference
import remex.client.stdlib.dsl.UnsupportedOperationException as UnsupportedOperationFault

private const val EMPTY_REDUCE = "Empty collection can't be reduced."
private const val EMPTY_LIST_REDUCE = "Empty list can't be reduced."

/**
 * The bodies of the collection functions of the stdlib, like those of `kotlin.collections`, written
 * with the program DSL. Programs call them through the stdlib API, like `list.Map { ... }`, which
 * documents each function.
 */
public interface CollectionFunctions : StdlibClientServiceInlines {

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.forEach(
        receiver: CollectionReference<T>,
        action: BlockScope<Return>.(T) -> Unit
    ) {
        For(receiver) { _, value ->
            action(value)
        }
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.forEachIndexed(
        receiver: CollectionReference<T>,
        action: BlockScope<Return>.(IntReference, T) -> Unit
    ) {
        forEachIndexedLoop(receiver, action)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.map(
        receiver: CollectionReference<T>,
        transform: BlockScope<Return>.(T) -> R
    ): ListReference<R> = mapLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.mapIndexed(
        receiver: CollectionReference<T>,
        transform: BlockScope<Return>.(IntReference, T) -> R
    ): ListReference<R> = mapIndexedLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.mapNotNull(
        receiver: CollectionReference<T>,
        transform: BlockScope<Return>.(T) -> OptionalReference<R>
    ): ListReference<R> = mapNotNullLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.flatMap(
        receiver: CollectionReference<T>,
        transform: BlockScope<Return>.(T) -> CollectionReference<R>
    ): ListReference<R> = flatMapLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filter(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = filterLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filterNot(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = filterLoop(receiver) { predicate(it).Not() }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filterIndexed(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(IntReference, T) -> BooleanReference
    ): ListReference<T> = filterIndexedLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.fold(
        receiver: CollectionReference<T>,
        initial: R,
        operation: BlockScope<Return>.(R, T) -> R
    ): R = foldLoop(receiver, initial, operation)

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduce(
        receiver: CollectionReference<T>,
        operation: BlockScope<Return>.(S, T) -> S
    ): S {
        If(receiver.IsEmpty()) {
            Throw(UnsupportedOperationFault(Literal(EMPTY_REDUCE)))
        }

        return reduceLoop(receiver, operation)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceOrNull(
        receiver: CollectionReference<T>,
        operation: BlockScope<Return>.(S, T) -> S
    ): OptionalReference<S> = reduceOrNullLoop(receiver, operation)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.joinToString(
        receiver: CollectionReference<T>,
        separator: StringReference?,
        prefix: StringReference?,
        postfix: StringReference?,
        limit: IntReference?,
        truncated: StringReference?,
        transform: (BlockScope<Return>.(T) -> StringReference)?
    ): StringReference {
        val collection = receiver.impl

        val texts = if (transform == null && collection.holdsBuiltins) {
            collection
        } else {
            textsLoop(receiver, limit, transform ?: { textOf(it) }).impl
        }

        return texts.joinToString(
            separator = separator ?: Literal(", "),
            prefix = prefix ?: Literal(""),
            postfix = postfix ?: Literal(""),
            limit = limit ?: Literal(-1),
            truncated = truncated ?: Literal("...")
        )
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.any(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = anyLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.all(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = anyLoop(receiver) { predicate(it).Not() }.Not()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.none(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = anyLoop(receiver, predicate).Not()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.count(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = countLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.find(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = findLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.first(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): T = required(findLoop(receiver, predicate), NO_MATCH)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.firstOrNull(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = findLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.last(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): T = required(findLastLoop(receiver, predicate), NO_MATCH)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.lastOrNull(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = findLastLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.indexOfFirst(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = indexOfLoop(receiver, predicate, last = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.indexOfLast(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = indexOfLoop(receiver, predicate, last = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxBy(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): T = required(bestByLoop(receiver, selector, max = true), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxByOrNull(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<T> = bestByLoop(receiver, selector, max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minBy(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): T = required(bestByLoop(receiver, selector, max = false), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minByOrNull(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<T> = bestByLoop(receiver, selector, max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxOf(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): R = bestOfLoop(receiver, selector, max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minOf(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): R = bestOfLoop(receiver, selector, max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfByte(
        receiver: CollectionReference<ByteReference>
    ): IntReference = receiver.impl.sum(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfShort(
        receiver: CollectionReference<ShortReference>
    ): IntReference = receiver.impl.sum(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfInt(
        receiver: CollectionReference<IntReference>
    ): IntReference = receiver.impl.sum(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfLong(
        receiver: CollectionReference<LongReference>
    ): LongReference = receiver.impl.sum(Literal(0L))

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfFloat(
        receiver: CollectionReference<FloatReference>
    ): FloatReference = receiver.impl.sum(Literal(0f))

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfDouble(
        receiver: CollectionReference<DoubleReference>
    ): DoubleReference = receiver.impl.sum(Literal(0.0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, N : NumberReference<N>> BlockScope<Return>.sumOf(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> N
    ): N = mapLoop(receiver, selector).impl.sum()

    // An empty collection gives 0.0 / 0.0, which is NaN, like Kotlin.
    context(provider: StdlibClientService.Provider)
    override fun <Return, N : NumberReference<N>> BlockScope<Return>.average(
        receiver: CollectionReference<N>
    ): DoubleReference = receiver.impl.sum(Literal(0.0)) / receiver.impl.size.ToDouble()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.distinctBy(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> K
    ): ListReference<T> = distinctByLoop(receiver, selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.takeWhile(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = takeWhileLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.dropWhile(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = dropWhileLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.partition(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): PairReference<ListReference<T>, ListReference<T>> = partitionLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, V> BlockScope<Return>.zip(
        receiver: CollectionReference<T>,
        other: CollectionReference<R>,
        transform: BlockScope<Return>.(T, R) -> V
    ): ListReference<V> =
        mapLoop(receiver.impl.zip(other.impl)) { pair ->
            transform(pair.impl.first, pair.impl.second)
        }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.groupBy(
        receiver: CollectionReference<T>,
        keySelector: BlockScope<Return>.(T) -> K
    ): MapReference<K, ListReference<T>> = groupByLoop(receiver, keySelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, V> BlockScope<Return>.associate(
        receiver: CollectionReference<T>,
        transform: BlockScope<Return>.(T) -> PairReference<K, V>
    ): MapReference<K, V> = associateLoop(receiver, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.associateBy(
        receiver: CollectionReference<T>,
        keySelector: BlockScope<Return>.(T) -> K
    ): MapReference<K, T> =
        associateLoop(receiver) { PairReferenceImpl(keySelector(it), it) }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.associateWith(
        receiver: CollectionReference<K>,
        valueSelector: BlockScope<Return>.(K) -> V
    ): MapReference<K, V> =
        associateLoop(receiver) { PairReferenceImpl(it, valueSelector(it)) }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.sortedBy(
        receiver: CollectionReference<T>,
        selector: BlockScope<*>.(T) -> R
    ): ListReference<T> = sortedByLoop(receiver, selector, descending = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.sortedByDescending(
        receiver: CollectionReference<T>,
        selector: BlockScope<*>.(T) -> R
    ): ListReference<T> where R : TypedReference<Comparable<*>> =
        sortedByLoop(receiver, selector, descending = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.sortedWith(
        receiver: CollectionReference<T>,
        comparator: ComparatorReference<T>
    ): ListReference<T> = sortedWithLoop(receiver, comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.maxWith(
        receiver: CollectionReference<T>,
        comparator: ComparatorReference<T>
    ): T = required(bestWithOrNullLoop(receiver, comparator, max = true), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.maxWithOrNull(
        receiver: CollectionReference<T>,
        comparator: ComparatorReference<T>
    ): OptionalReference<T> = bestWithOrNullLoop(receiver, comparator, max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.minWith(
        receiver: CollectionReference<T>,
        comparator: ComparatorReference<T>
    ): T = required(bestWithOrNullLoop(receiver, comparator, max = false), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.minWithOrNull(
        receiver: CollectionReference<T>,
        comparator: ComparatorReference<T>
    ): OptionalReference<T> = bestWithOrNullLoop(receiver, comparator, max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.filterTo(
        receiver: CollectionReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): C {
        For(receiver) { _, value ->
            If(predicate(value)) {
                destination.Add(value)
            }
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.filterNotTo(
        receiver: CollectionReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): C {
        return filterTo(receiver, destination) { predicate(it).Not() }
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C> BlockScope<Return>.filterIndexedTo(
        receiver: CollectionReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(IntReference, T) -> BooleanReference
    ): C where C : MutableCollectionReference<in T> {
        var index by 0

        For(receiver) { _, value ->
            If(predicate(index, value)) {
                destination.Add(value)
            }

            index++
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C : MutableCollectionReference<in R>> BlockScope<Return>.mapTo(
        receiver: CollectionReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> R
    ): C {
        For(receiver) { _, value ->
            destination.Add(transform(value))
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C> BlockScope<Return>.mapIndexedTo(
        receiver: CollectionReference<T>,
        destination: C,
        transform: BlockScope<Return>.(IntReference, T) -> R
    ): C where C : MutableCollectionReference<in R> {
        var index by 0

        For(receiver) { _, value ->
            destination.Add(transform(index, value))
            index++
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C> BlockScope<Return>.mapNotNullTo(
        receiver: CollectionReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> OptionalReference<R>
    ): C where C : MutableCollectionReference<in R> {
        For(receiver) { _, value ->
            val transformed by transform(value)

            If(transformed.IsNotNull()) {
                destination.Add(transformed.OrThrow())
            }
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C : MutableCollectionReference<in R>> BlockScope<Return>.flatMapTo(
        receiver: CollectionReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> CollectionReference<R>
    ): C {
        For(receiver) { _, value ->
            For(transform(value)) { _, element ->
                destination.Add(element)
            }
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, V, M> BlockScope<Return>.associateTo(
        receiver: CollectionReference<T>,
        destination: M,
        transform: BlockScope<Return>.(T) -> PairReference<K, V>
    ): M where M : MutableMapReference<in K, in V> {
        For(receiver) { _, value ->
            val pair by transform(value)
            destination[pair.First] = pair.Second
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, M> BlockScope<Return>.associateByTo(
        receiver: CollectionReference<T>,
        destination: M,
        keySelector: BlockScope<Return>.(T) -> K
    ): M where M : MutableMapReference<in K, in T> {
        For(receiver) { _, value ->
            destination[keySelector(value)] = value
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, M> BlockScope<Return>.associateWithTo(
        receiver: CollectionReference<K>,
        destination: M,
        valueSelector: BlockScope<Return>.(K) -> V
    ): M where M : MutableMapReference<in K, in V> {
        For(receiver) { _, value ->
            destination[value] = valueSelector(value)
        }

        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.toCollection(
        receiver: CollectionReference<T>,
        destination: C
    ): C {
        val _ = destination.AddAll(receiver)
        return destination
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.findLast(
        receiver: CollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = findLastLoop(receiver, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxOfOrNull(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<R> = bestOrNull(mapLoop(receiver, selector), max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minOfOrNull(
        receiver: CollectionReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<R> = bestOrNull(mapLoop(receiver, selector), max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.foldIndexed(
        receiver: CollectionReference<T>,
        initial: R,
        operation: BlockScope<Return>.(IntReference, R, T) -> R
    ): R {
        var accumulator by Variable(initial)
        var index by 0

        For(receiver) { _, value ->
            accumulator = operation(index, accumulator, value)
            index++
        }

        return accumulator
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceIndexed(
        receiver: CollectionReference<T>,
        operation: BlockScope<Return>.(IntReference, S, T) -> S
    ): S {
        If(receiver.IsEmpty()) {
            Throw(UnsupportedOperationFault(Literal(EMPTY_REDUCE)))
        }

        var accumulator by Variable<S>(receiver.impl.first())
        var index by 0

        For(receiver) { _, value ->
            If(index GreaterThan Literal(0)) {
                accumulator = operation(index, accumulator, value)
            }

            index++
        }

        return accumulator
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.runningFold(
        receiver: CollectionReference<T>,
        initial: R,
        operation: BlockScope<Return>.(R, T) -> R
    ): ListReference<R> {
        var accumulator by Variable(initial)
        val folded = MutableListOf(initial)

        For(receiver) { _, value ->
            accumulator = operation(accumulator, value)
            folded.Add(accumulator)
        }

        return folded
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : CollectionReference<T>> BlockScope<Return>.onEach(
        receiver: C,
        action: BlockScope<Return>.(T) -> Unit
    ): C {
        For(receiver) { _, value ->
            action(value)
        }

        return receiver
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.windowed(
        receiver: CollectionReference<T>,
        size: IntReference,
        step: IntReference?,
        partialWindows: BooleanReference?,
        transform: BlockScope<*>.(ListReference<T>) -> R
    ): ListReference<R> {
        val windows = receiver.impl.windowed(
            size = size,
            step = step ?: Literal(1),
            partialWindows = partialWindows ?: Literal(false)
        )

        return mapLoop(windows, transform)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.removeAll(
        receiver: MutableCollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = receiver.RemoveAll(filterLoop(receiver, predicate))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.retainAll(
        receiver: MutableCollectionReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = receiver.RetainAll(filterLoop(receiver, predicate))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.isNotEmpty(
        receiver: CollectionReference<T>
    ): BooleanReference = receiver.impl.size.impl.NotEquals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.any(
        receiver: CollectionReference<T>
    ): BooleanReference = receiver.impl.size.impl.NotEquals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.none(
        receiver: CollectionReference<T>
    ): BooleanReference = receiver.impl.size.impl.Equals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.count(
        receiver: CollectionReference<T>
    ): IntReference = receiver.impl.size

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.first(
        receiver: CollectionReference<T>
    ): T = receiver.impl.first()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.last(
        receiver: CollectionReference<T>
    ): T = receiver.impl.last()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.firstOrNull(
        receiver: CollectionReference<T>
    ): OptionalReference<T> = receiver.impl.firstOrNull()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.lastOrNull(
        receiver: CollectionReference<T>
    ): OptionalReference<T> = receiver.impl.lastOrNull()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.random(
        receiver: CollectionReference<T>
    ): T = receiver.impl.random()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.max(
        receiver: CollectionReference<T>
    ): T = required(bestOrNull(receiver, max = true), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.min(
        receiver: CollectionReference<T>
    ): T = required(bestOrNull(receiver, max = false), EMPTY)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.maxOrNull(
        receiver: CollectionReference<T>
    ): OptionalReference<T> = bestOrNull(receiver, max = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.minOrNull(
        receiver: CollectionReference<T>
    ): OptionalReference<T> = bestOrNull(receiver, max = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.toList(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.copy()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.toSet(
        receiver: CollectionReference<T>
    ): SetReference<T> = receiver.impl.toSet()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.asFlow(
        receiver: CollectionReference<T>
    ): FlowReference<T> = receiver.impl.asFlow()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.distinct(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.distinct()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.intersect(
        receiver: CollectionReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.intersect(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.union(
        receiver: CollectionReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.unionOf(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.subtract(
        receiver: CollectionReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.subtract(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.zip(
        receiver: CollectionReference<T>,
        other: CollectionReference<R>
    ): ListReference<PairReference<T, R>> = receiver.impl.zip(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.chunked(
        receiver: CollectionReference<T>,
        size: IntReference
    ): ListReference<ListReference<T>> = receiver.impl.chunked(size)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.windowed(
        receiver: CollectionReference<T>,
        size: IntReference,
        step: IntReference?,
        partialWindows: BooleanReference?
    ): ListReference<ListReference<T>> =
        receiver.impl.windowed(size, step ?: Literal(1), partialWindows ?: Literal(false))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.take(
        receiver: CollectionReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.take(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.drop(
        receiver: CollectionReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.drop(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.shuffled(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.shuffled()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.reversed(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.reversed()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.sorted(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.sorted(descending = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.sortedDescending(
        receiver: CollectionReference<T>
    ): ListReference<T> = receiver.impl.sorted(descending = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.toMap(
        receiver: CollectionReference<PairReference<K, V>>
    ): MapReference<K, V> = receiver.impl.toMap()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.getOrNull(
        receiver: ListReference<T>,
        index: IntReference
    ): OptionalReference<T> = receiver.impl.getOrNull(index)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.takeLast(
        receiver: ListReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.takeLast(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.dropLast(
        receiver: ListReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.dropLast(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceIndexedOrNull(
        receiver: CollectionReference<T>,
        operation: BlockScope<Return>.(IntReference, S, T) -> S
    ): OptionalReference<S> {
        var accumulator by Variable<OptionalReference<S>>(receiver.impl.firstOrNull())
        var index by 0

        For(receiver) { _, value ->
            If(index GreaterThan Literal(0)) {
                accumulator = Optional(operation(index, accumulator.OrThrow(), value))
            }

            index++
        }

        return accumulator
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceRight(
        receiver: ListReference<T>,
        operation: BlockScope<Return>.(T, S) -> S
    ): S {
        If(receiver.IsEmpty()) {
            Throw(UnsupportedOperationFault(Literal(EMPTY_LIST_REDUCE)))
        }

        return reduceLoop<Return, S, T>(receiver.impl.reversed()) { accumulator, value ->
            operation(value, accumulator)
        }
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceRightOrNull(
        receiver: ListReference<T>,
        operation: BlockScope<Return>.(T, S) -> S
    ): OptionalReference<S> =
        reduceOrNullLoop<Return, S, T>(receiver.impl.reversed()) { accumulator, value ->
            operation(value, accumulator)
        }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, M> BlockScope<Return>.groupByTo(
        receiver: CollectionReference<T>,
        destination: M,
        keySelector: BlockScope<Return>.(T) -> K
    ): M where M : MutableMapReference<K, MutableListReference<T>> {
        val empty = receiver.impl.emptied()

        For(receiver) { _, value ->
            val group = getOrElseLoop(destination, keySelector(value), put = destination) {
                empty.ToMutableList()
            }

            group.Add(value)
        }

        return destination
    }
}