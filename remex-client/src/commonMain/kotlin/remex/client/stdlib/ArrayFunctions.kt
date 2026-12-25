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

import remex.client.compiler.block.reduceLoop
import remex.client.compiler.reference.bytes
import remex.client.compiler.reference.chunked
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.copy
import remex.client.compiler.reference.distinct
import remex.client.compiler.reference.drop
import remex.client.compiler.reference.dropLast
import remex.client.compiler.reference.equalTo
import remex.client.compiler.reference.first
import remex.client.compiler.reference.firstOrNull
import remex.client.compiler.reference.getOrNull
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.indexOf
import remex.client.compiler.reference.intersect
import remex.client.compiler.reference.last
import remex.client.compiler.reference.lastIndexOf
import remex.client.compiler.reference.lastOrNull
import remex.client.compiler.reference.random
import remex.client.compiler.reference.reversed
import remex.client.compiler.reference.shuffled
import remex.client.compiler.reference.size
import remex.client.compiler.reference.sorted
import remex.client.compiler.reference.subtract
import remex.client.compiler.reference.take
import remex.client.compiler.reference.takeLast
import remex.client.compiler.reference.text
import remex.client.compiler.reference.toSet
import remex.client.compiler.reference.unionOf
import remex.client.compiler.reference.view
import remex.client.compiler.reference.windowed
import remex.client.compiler.reference.zip
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.ComparatorReference
import remex.client.dsl.reference.MutableCollectionReference
import remex.client.dsl.reference.MutableMapReference
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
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

/**
 * The bodies of the array functions of the stdlib, which read an array like a collection. Programs
 * call them through the stdlib API, which documents each function.
 */
public interface ArrayFunctions : CollectionFunctions {

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.forEach(
        receiver: ArrayReference<T>,
        action: BlockScope<Return>.(T) -> Unit
    ) {
        forEach(receiver.impl.view(), action)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.forEachIndexed(
        receiver: ArrayReference<T>,
        action: BlockScope<Return>.(IntReference, T) -> Unit
    ) {
        forEachIndexed(receiver.impl.view(), action)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.map(
        receiver: ArrayReference<T>,
        transform: BlockScope<Return>.(T) -> R
    ): ListReference<R> = map(receiver.impl.view(), transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.mapIndexed(
        receiver: ArrayReference<T>,
        transform: BlockScope<Return>.(IntReference, T) -> R
    ): ListReference<R> = mapIndexed(receiver.impl.view(), transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.mapNotNull(
        receiver: ArrayReference<T>,
        transform: BlockScope<Return>.(T) -> OptionalReference<R>
    ): ListReference<R> = mapNotNull(receiver.impl.view(), transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.flatMap(
        receiver: ArrayReference<T>,
        transform: BlockScope<Return>.(T) -> CollectionReference<R>
    ): ListReference<R> = flatMap(receiver.impl.view(), transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filter(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = filter(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filterNot(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = filterNot(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.filterIndexed(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(IntReference, T) -> BooleanReference
    ): ListReference<T> = filterIndexed(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.fold(
        receiver: ArrayReference<T>,
        initial: R,
        operation: BlockScope<Return>.(R, T) -> R
    ): R = fold(receiver.impl.view(), initial, operation)

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduce(
        receiver: ArrayReference<T>,
        operation: BlockScope<Return>.(S, T) -> S
    ): S {
        If(receiver.impl.size.impl.Equals(Literal(0))) {
            Throw(UnsupportedOperationFault(Literal("Empty array can't be reduced.")))
        }

        return reduceLoop(receiver.impl.view(), operation)
    }

    context(provider: StdlibClientService.Provider)
    override fun <Return, S, T : S> BlockScope<Return>.reduceOrNull(
        receiver: ArrayReference<T>,
        operation: BlockScope<Return>.(S, T) -> S
    ): OptionalReference<S> = reduceOrNull(receiver.impl.view(), operation)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.joinToString(
        receiver: ArrayReference<T>,
        separator: StringReference?,
        prefix: StringReference?,
        postfix: StringReference?,
        limit: IntReference?,
        truncated: StringReference?,
        transform: (BlockScope<Return>.(T) -> StringReference)?
    ): StringReference =
        joinToString(receiver.impl.view(), separator, prefix, postfix, limit, truncated, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.any(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = any(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.all(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = all(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.none(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): BooleanReference = none(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.count(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = count(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.find(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = find(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.first(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): T = first(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.firstOrNull(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = firstOrNull(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.last(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): T = last(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.lastOrNull(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): OptionalReference<T> = lastOrNull(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.indexOfFirst(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = indexOfFirst(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.indexOfLast(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): IntReference = indexOfLast(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxBy(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): T = maxBy(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxByOrNull(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<T> = maxByOrNull(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minBy(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): T = minBy(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minByOrNull(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): OptionalReference<T> = minByOrNull(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.maxOf(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): R = maxOf(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.minOf(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> R
    ): R = minOf(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfByte(
        receiver: ArrayReference<ByteReference>
    ): IntReference = sumOfByte(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfShort(
        receiver: ArrayReference<ShortReference>
    ): IntReference = sumOfShort(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfInt(
        receiver: ArrayReference<IntReference>
    ): IntReference = sumOfInt(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfLong(
        receiver: ArrayReference<LongReference>
    ): LongReference = sumOfLong(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfFloat(
        receiver: ArrayReference<FloatReference>
    ): FloatReference = sumOfFloat(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.sumOfDouble(
        receiver: ArrayReference<DoubleReference>
    ): DoubleReference = sumOfDouble(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, N : NumberReference<N>> BlockScope<Return>.sumOf(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> N
    ): N = sumOf(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, N : NumberReference<N>> BlockScope<Return>.average(
        receiver: ArrayReference<N>
    ): DoubleReference = average(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.distinctBy(
        receiver: ArrayReference<T>,
        selector: BlockScope<Return>.(T) -> K
    ): ListReference<T> = distinctBy(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.takeWhile(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = takeWhile(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.dropWhile(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): ListReference<T> = dropWhile(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.partition(
        receiver: ArrayReference<T>,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): PairReference<ListReference<T>, ListReference<T>> =
        partition(receiver.impl.view(), predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, V> BlockScope<Return>.zip(
        receiver: ArrayReference<T>,
        other: CollectionReference<R>,
        transform: BlockScope<Return>.(T, R) -> V
    ): ListReference<V> = zip(receiver.impl.view(), other, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.groupBy(
        receiver: ArrayReference<T>,
        keySelector: BlockScope<Return>.(T) -> K
    ): MapReference<K, ListReference<T>> = groupBy(receiver.impl.view(), keySelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, V> BlockScope<Return>.associate(
        receiver: ArrayReference<T>,
        transform: BlockScope<Return>.(T) -> PairReference<K, V>
    ): MapReference<K, V> = associate(receiver.impl.view(), transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K> BlockScope<Return>.associateBy(
        receiver: ArrayReference<T>,
        keySelector: BlockScope<Return>.(T) -> K
    ): MapReference<K, T> = associateBy(receiver.impl.view(), keySelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V> BlockScope<Return>.associateWith(
        receiver: ArrayReference<K>,
        valueSelector: BlockScope<Return>.(K) -> V
    ): MapReference<K, V> = associateWith(receiver.impl.view(), valueSelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R : TypedReference<Comparable<*>>> BlockScope<Return>.sortedBy(
        receiver: ArrayReference<T>,
        selector: BlockScope<*>.(T) -> R
    ): ListReference<T> = sortedBy(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.sortedByDescending(
        receiver: ArrayReference<T>,
        selector: BlockScope<*>.(T) -> R
    ): ListReference<T> where R : TypedReference<Comparable<*>> =
        sortedByDescending(receiver.impl.view(), selector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.sortedWith(
        receiver: ArrayReference<T>,
        comparator: ComparatorReference<T>
    ): ListReference<T> = sortedWith(receiver.impl.view(), comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.maxWith(
        receiver: ArrayReference<T>,
        comparator: ComparatorReference<T>
    ): T = maxWith(receiver.impl.view(), comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.maxWithOrNull(
        receiver: ArrayReference<T>,
        comparator: ComparatorReference<T>
    ): OptionalReference<T> = maxWithOrNull(receiver.impl.view(), comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.minWith(
        receiver: ArrayReference<T>,
        comparator: ComparatorReference<T>
    ): T = minWith(receiver.impl.view(), comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.minWithOrNull(
        receiver: ArrayReference<T>,
        comparator: ComparatorReference<T>
    ): OptionalReference<T> = minWithOrNull(receiver.impl.view(), comparator)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.filterTo(
        receiver: ArrayReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): C = filterTo(receiver.impl.view(), destination, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.filterNotTo(
        receiver: ArrayReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(T) -> BooleanReference
    ): C = filterNotTo(receiver.impl.view(), destination, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C> BlockScope<Return>.filterIndexedTo(
        receiver: ArrayReference<T>,
        destination: C,
        predicate: BlockScope<Return>.(IntReference, T) -> BooleanReference
    ): C where C : MutableCollectionReference<in T> =
        filterIndexedTo(receiver.impl.view(), destination, predicate)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C : MutableCollectionReference<in R>> BlockScope<Return>.mapTo(
        receiver: ArrayReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> R
    ): C = mapTo(receiver.impl.view(), destination, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C> BlockScope<Return>.mapIndexedTo(
        receiver: ArrayReference<T>,
        destination: C,
        transform: BlockScope<Return>.(IntReference, T) -> R
    ): C where C : MutableCollectionReference<in R> =
        mapIndexedTo(receiver.impl.view(), destination, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C> BlockScope<Return>.mapNotNullTo(
        receiver: ArrayReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> OptionalReference<R>
    ): C where C : MutableCollectionReference<in R> =
        mapNotNullTo(receiver.impl.view(), destination, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R, C : MutableCollectionReference<in R>> BlockScope<Return>.flatMapTo(
        receiver: ArrayReference<T>,
        destination: C,
        transform: BlockScope<Return>.(T) -> CollectionReference<R>
    ): C = flatMapTo(receiver.impl.view(), destination, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, V, M> BlockScope<Return>.associateTo(
        receiver: ArrayReference<T>,
        destination: M,
        transform: BlockScope<Return>.(T) -> PairReference<K, V>
    ): M where M : MutableMapReference<in K, in V> =
        associateTo(receiver.impl.view(), destination, transform)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, K, M> BlockScope<Return>.associateByTo(
        receiver: ArrayReference<T>,
        destination: M,
        keySelector: BlockScope<Return>.(T) -> K
    ): M where M : MutableMapReference<in K, in T> =
        associateByTo(receiver.impl.view(), destination, keySelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, K, V, M> BlockScope<Return>.associateWithTo(
        receiver: ArrayReference<K>,
        destination: M,
        valueSelector: BlockScope<Return>.(K) -> V
    ): M where M : MutableMapReference<in K, in V> =
        associateWithTo(receiver.impl.view(), destination, valueSelector)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, C : MutableCollectionReference<in T>> BlockScope<Return>.toCollection(
        receiver: ArrayReference<T>,
        destination: C
    ): C = toCollection(receiver.impl.view(), destination)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.isEmpty(
        receiver: ArrayReference<T>
    ): BooleanReference = receiver.impl.size.impl.Equals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.isNotEmpty(
        receiver: ArrayReference<T>
    ): BooleanReference = receiver.impl.size.impl.NotEquals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.any(
        receiver: ArrayReference<T>
    ): BooleanReference = receiver.impl.size.impl.NotEquals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.none(
        receiver: ArrayReference<T>
    ): BooleanReference = receiver.impl.size.impl.Equals(Literal(0))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.count(
        receiver: ArrayReference<T>
    ): IntReference = receiver.impl.size

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.getOrNull(
        receiver: ArrayReference<T>,
        index: IntReference
    ): OptionalReference<T> = receiver.impl.getOrNull(index)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.first(
        receiver: ArrayReference<T>
    ): T = receiver.impl.first()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.last(
        receiver: ArrayReference<T>
    ): T = receiver.impl.last()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.firstOrNull(
        receiver: ArrayReference<T>
    ): OptionalReference<T> = receiver.impl.firstOrNull()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.lastOrNull(
        receiver: ArrayReference<T>
    ): OptionalReference<T> = receiver.impl.lastOrNull()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.random(
        receiver: ArrayReference<T>
    ): T = receiver.impl.random()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.contains(
        receiver: ArrayReference<T>,
        element: T
    ): BooleanReference = receiver.impl.view().impl.contains(element)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.indexOf(
        receiver: ArrayReference<T>,
        element: T
    ): IntReference = receiver.impl.view().impl.indexOf(element)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.lastIndexOf(
        receiver: ArrayReference<T>,
        element: T
    ): IntReference = receiver.impl.view().impl.lastIndexOf(element)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.max(
        receiver: ArrayReference<T>
    ): T = max(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.min(
        receiver: ArrayReference<T>
    ): T = min(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.maxOrNull(
        receiver: ArrayReference<T>
    ): OptionalReference<T> = maxOrNull(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.minOrNull(
        receiver: ArrayReference<T>
    ): OptionalReference<T> = minOrNull(receiver.impl.view())

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.toList(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.copy()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.asList(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.view()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.toSet(
        receiver: ArrayReference<T>
    ): SetReference<T> = receiver.impl.toSet()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.asFlow(
        receiver: ArrayReference<T>
    ): FlowReference<T> = receiver.impl.asFlow()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.distinct(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.distinct()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.intersect(
        receiver: ArrayReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.intersect(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.union(
        receiver: ArrayReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.unionOf(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.subtract(
        receiver: ArrayReference<T>,
        other: CollectionReference<T>
    ): SetReference<T> = receiver.impl.subtract(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T, R> BlockScope<Return>.zip(
        receiver: ArrayReference<T>,
        other: CollectionReference<R>
    ): ListReference<PairReference<T, R>> = receiver.impl.zip(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.chunked(
        receiver: ArrayReference<T>,
        size: IntReference
    ): ListReference<ListReference<T>> = receiver.impl.chunked(size)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.windowed(
        receiver: ArrayReference<T>,
        size: IntReference,
        step: IntReference?,
        partialWindows: BooleanReference?
    ): ListReference<ListReference<T>> =
        receiver.impl.windowed(size, step ?: Literal(1), partialWindows ?: Literal(false))

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.take(
        receiver: ArrayReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.take(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.takeLast(
        receiver: ArrayReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.takeLast(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.drop(
        receiver: ArrayReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.drop(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.dropLast(
        receiver: ArrayReference<T>,
        n: IntReference
    ): ListReference<T> = receiver.impl.dropLast(n)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.shuffled(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.shuffled()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.reversed(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.reversed()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.sorted(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.sorted(descending = false)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T : TypedReference<Comparable<*>>> BlockScope<Return>.sortedDescending(
        receiver: ArrayReference<T>
    ): ListReference<T> = receiver.impl.sorted(descending = true)

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.contentToString(
        receiver: ArrayReference<T>
    ): StringReference = receiver.impl.text()

    context(provider: StdlibClientService.Provider)
    override fun <Return, T> BlockScope<Return>.contentEquals(
        receiver: ArrayReference<T>,
        other: ArrayReference<T>
    ): BooleanReference = receiver.impl.equalTo(other.impl)

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.isEmpty(
        receiver: ByteArrayReference
    ): BooleanReference = receiver.impl.IsEmpty()

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.isNotEmpty(
        receiver: ByteArrayReference
    ): BooleanReference = receiver.impl.IsNotEmpty()

    context(provider: StdlibClientService.Provider)
    override fun <Return> BlockScope<Return>.toList(
        receiver: ByteArrayReference
    ): ListReference<ByteReference> = receiver.bytes()
}
