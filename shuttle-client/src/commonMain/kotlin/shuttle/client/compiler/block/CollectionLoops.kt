package shuttle.client.compiler.block

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.copy
import shuttle.internal.instruction.AddArithmeticOperationInstruction
import shuttle.internal.instruction.LtComparisonOperationInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.PairReference
import shuttle.reference.DoubleReference
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.client.compiler.reference.toMap
import shuttle.client.compiler.reference.required
import shuttle.client.compiler.reference.firstOrNull
import shuttle.client.compiler.reference.distinctBy
import shuttle.client.compiler.reference.bestOrNull
import shuttle.client.compiler.reference.bestIndex
import shuttle.reference.ArrayReference
import shuttle.reference.MapReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.compiler.reference.readFrom
import shuttle.client.compiler.reference.optionalOf
import shuttle.client.compiler.reference.OptionalReferenceInternal
import shuttle.client.compiler.reference.lookup
import shuttle.client.compiler.reference.emptyShapedMap
import shuttle.client.compiler.reference.emptied
import shuttle.client.compiler.reference.emptyShaped
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.getOrNull
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.leavesOf
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.sortedBy
import shuttle.client.compiler.reference.textOf
import shuttle.client.compiler.reference.zipLeaves
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.ComparatorReference
import shuttle.client.dsl.reference.ComparatorKey
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.NumberReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference
import shuttle.reference.TypedReference

// The collection functions of a block, compiled to loops written with the block's own DSL.
// A lambda runs in the loop body, so it may use the whole DSL.

// The elements are built like the first value the transform gives.
internal fun <R, T, U> BlockScope<R>.mapLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(value: T) -> U
): ListReference<U> {
    var shape: U? = null
    val result = emptyShaped<U> { shapeOf(shape) }.ToMutableList()

    For(collection) { _, value ->
        val transformed = transform(value)

        shape = transformed
        result += transformed
    }

    return result
}

internal fun <R, T> BlockScope<R>.filterLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): ListReference<T> {
    val result = collection.impl.emptied().ToMutableList()

    For(collection) { _, value ->
        If(predicate(value)) {
            result += value
        }
    }

    return result
}

internal fun <R, T, A> BlockScope<R>.foldLoop(
    collection: CollectionReference<T>,
    initial: A,
    operation: BlockScope<R>.(accumulator: A, value: T) -> A
): A {
    var accumulator by Variable(initial)

    For(collection) { _, value ->
        accumulator = operation(accumulator, value)
    }

    return accumulator
}

internal fun <R, T> BlockScope<R>.joinLoop(
    collection: CollectionReference<T>,
    separator: StringReference,
    prefix: StringReference,
    postfix: StringReference,
    limit: IntReference,
    truncated: StringReference,
    transform: (BlockScope<R>.(value: T) -> StringReference)?
): StringReference {
    var text by prefix
    var count by 0

    // Like Kotlin, the separator comes before the element the limit stops at.
    For(collection) { control, value ->
        count++

        If(count GreaterThan Literal(1)) {
            text += separator
        }

        If((limit GreaterThanOrEqual Literal(0)) And (count GreaterThan limit)) {
            control.Break()
        }

        text += transform?.invoke(this, value) ?: textOf(value)
    }

    If((limit GreaterThanOrEqual Literal(0)) And (count GreaterThan limit)) {
        text += truncated
    }

    return text + postfix
}

// Stops at the first element the predicate holds for.
internal fun <R, T> BlockScope<R>.anyLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): BooleanReference {
    var found by false

    For(collection) { control, value ->
        If(predicate(value)) {
            found = Literal(true)
            control.Break()
        }
    }

    return found
}

internal fun <R, T> BlockScope<R>.countLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): IntReference {
    var count by 0

    For(collection) { _, value ->
        If(predicate(value)) {
            count++
        }
    }

    return count
}

// The element is read where it is found, so later changes of the collection do not reach it.
internal fun <R, T> BlockScope<R>.findLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): OptionalReference<T> {
    val element by collection.impl.getOrNull(indexOfLoop(collection, predicate, last = false))
    return element
}

internal fun <R, T> BlockScope<R>.findLastLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): OptionalReference<T> {
    val element by collection.impl.getOrNull(indexOfLoop(collection, predicate, last = true))
    return element
}

// The index of the first or last element the predicate holds for, or -1. The search for the
// first stops there.
internal fun <R, T> BlockScope<R>.indexOfLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference,
    last: Boolean
): IntReference {
    var index by 0
    var found by -1

    For(collection) { control, value ->
        If(predicate(value)) {
            found = index

            if (!last) {
                control.Break()
            }
        }

        index++
    }

    return found
}

// The value, which NoSuchElementException replaces when it is null.
internal fun <R, T> BlockScope<R>.required(
    value: OptionalReference<T>,
    message: String
): T {
    val checked by Variable(value.required(message))
    return checked
}

// Bytes and shorts sum to an Int, which the type of the elements cannot hold, so their Sum maps
// them first.
internal fun <R, N : NumberReference<N>> BlockScope<R>.sumLoop(
    collection: CollectionReference<N>
): N {
    val sample = collection.impl.element { error("A sample element is never read") }

    val zero = when (leavesOf(sample).single().valueType) {
        ValueType.OfInt -> Literal(0)
        ValueType.OfLong -> Literal(0L)
        ValueType.OfFloat -> Literal(0f)
        ValueType.OfDouble -> Literal(0.0)
        else -> error("Bytes and shorts sum to an Int, through their own Sum")
    }

    var total by Variable(sample.mapLeaves { leavesOf(zero).single().operand })

    For(collection) { _, value ->
        total = total.zipLeaves(value) { leaf, other ->
            leaf.operation(other!!.operand, AddArithmeticOperationInstruction)
        }
    }

    return total
}

// The first element that beats every other, like Kotlin's max and min. An empty collection
// throws NoSuchElementException when its first element is read.
internal fun <R, N : NumberReference<N>> BlockScope<R>.bestLoop(
    collection: CollectionReference<N>,
    beats: (value: N, best: N) -> BooleanReference
): N {
    var best by Variable(collection.impl.first())

    For(collection) { _, value ->
        If(beats(value, best)) {
            best = value
        }
    }

    return best
}

internal fun <R, T, K : TypedReference<Comparable<*>>> BlockScope<R>.sortedByLoop(
    collection: CollectionReference<T>,
    selector: BlockScope<R>.(value: T) -> K,
    descending: Boolean
): ListReference<T> {
    val keys = mapLoop(collection, selector)
    val sorted by collection.impl.sortedBy(keys.impl, descending)

    return sorted
}

///////////////////////////////////////////////////////////////////////////
// Arrays and in place
///////////////////////////////////////////////////////////////////////////

// A stable sort by each key in turn, from the last, so the first key decides and the next ones
// break its ties, like the comparator. A comparator with its own comparisons merge sorts instead.
internal fun <R, T> BlockScope<R>.sortedWithLoop(
    collection: CollectionReference<T>,
    comparator: ComparatorReference<T>
): ListReference<T> {
    val selectors = comparator.keys.map { key ->
        when (key) {
            is ComparatorKey.Selector -> key
            is ComparatorKey.Comparison -> return mergeSortedLoop(collection, comparator)
        }
    }

    var sorted: ListReference<T>? = null

    selectors.asReversed().forEach { key ->
        val source = sorted ?: collection
        val keys = mapLoop(source) { value -> ordinalKey(key.selector(this, value)) }
        val next by source.impl.sortedBy(keys.impl, key.descending)

        sorted = next
    }

    // Without keys every value ties, so the order stays, in a new list like Kotlin's.
    return sorted ?: collection.impl.copy()
}

// A stable merge sort comparing the elements in the program, its runs doubling in size.
private fun <R, T> BlockScope<R>.mergeSortedLoop(
    collection: CollectionReference<T>,
    comparator: ComparatorReference<T>
): ListReference<T> {
    var source by collection.ToMutableList()
    var target by source.ToMutableList()
    val size by source.Size
    var width by 1

    While(width LessThan size) {
        var start by 0

        While(start LessThan size) {
            var middle by start + width
            var end by middle + width

            If(size LessThan middle) {
                middle = size
            }

            If(size LessThan end) {
                end = size
            }

            var left by start
            var right by middle
            var index by start

            // The left element comes first unless the right one comes strictly before it.
            While(index LessThan end) {
                var takesLeft by left LessThan middle

                If(takesLeft And (right LessThan end)) {
                    val order = compareLoop(comparator, source[left], source[right])
                    takesLeft = order LessThanOrEqual Literal(0)
                }

                If(takesLeft) {
                    target[index] = source[left]
                    left = left + Literal(1)
                }.Else {
                    target[index] = source[right]
                    right = right + Literal(1)
                }

                index = index + Literal(1)
            }

            start = end
        }

        // The merged runs are the source of the next, wider, merge.
        val merged by target
        target = source
        source = merged
        width = width + width
    }

    return source
}

// The order of two values by the comparator, negative when the first one comes first. The first
// key that tells them apart decides.
internal fun <R, T> BlockScope<R>.compareLoop(
    comparator: ComparatorReference<T>,
    first: T,
    second: T
): IntReference {
    var order by 0

    comparator.keys.forEach { key ->
        If(order Equals Literal(0)) {
            val compared = when (key) {
                is ComparatorKey.Selector -> {
                    compareKeys(key.selector(this, first), key.selector(this, second))
                }

                is ComparatorKey.Comparison -> key.comparison(this, first, second)
            }

            order = if (key.descending) -compared else compared
        }
    }

    return order
}

// Like Kotlin's compareValues: a null key comes first, then the order of the values. The values
// are compared once both are present.
internal fun <R> BlockScope<R>.compareKeys(
    first: OptionalReference<TypedReference<Comparable<*>>>,
    second: OptionalReference<TypedReference<Comparable<*>>>
): IntReference {
    var order by 0
    val firstNull by optionalOf(first).IsNull()
    val secondNull by optionalOf(second).IsNull()

    When<Unit> {
        (firstNull And secondNull) {}
        (firstNull) { order = Literal(-1) }
        (secondNull) { order = Literal(1) }
        (lessThan(first, second)) { order = Literal(-1) }
        (lessThan(second, first)) { order = Literal(1) }
    }

    return order
}

// Two comparable values of the same type, compared like Kotlin's <, once both are present. A
// composite compares through its order.
private fun lessThan(
    first: OptionalReference<TypedReference<Comparable<*>>>,
    second: OptionalReference<TypedReference<Comparable<*>>>
): BooleanReference {
    val left = optionalOf(first)
    val right = optionalOf(second)
    val composite = left.value as? CompositeReferenceImpl<*, *>
    val other = right.value as? CompositeReferenceImpl<*, *>

    if (composite != null && other != null) {
        return composite.compareTo(other).impl.LessThan(LiteralScopeImpl.Literal(0))
    }

    return BuiltinType.Boolean(left.operation(right.operand, LtComparisonOperationInstruction))
}

// A nullable enum key as the position of its entry, a nullable builtin, which is null when the
// enum is, so that the server orders it by its first leaf. Any other key stays as it is.
private fun ordinalKey(
    key: OptionalReference<TypedReference<Comparable<*>>>
): OptionalReference<TypedReference<Comparable<*>>> {
    val optional = optionalOf(key)
    val composite = optional.value as? CompositeReferenceImpl<*, *>

    if (optional.checksItself) {
        return key
    }

    return composite?.ordinal ?: key
}

// The first greatest or least element by the comparator, like Kotlin's maxWithOrNull and
// minWithOrNull. Null for an empty collection.
internal fun <R, T> BlockScope<R>.bestWithOrNullLoop(
    collection: CollectionReference<T>,
    comparator: ComparatorReference<T>,
    max: Boolean
): OptionalReference<T> {
    var best by Variable<OptionalReference<T>>(collection.impl.firstOrNull())

    For(collection) { _, value ->
        val order = compareLoop(comparator, value, best.OrThrow())

        If(if (max) order GreaterThan Literal(0) else order LessThan Literal(0)) {
            best = Optional(value)
        }
    }

    return best
}

// The elements are built like the first one the lambda gives. The array holds the list it fills.
internal fun <R, E> BlockScope<R>.arrayLoop(
    size: IntReference,
    init: BlockScope<R>.(index: IntReference) -> E
): ArrayReference<E> {
    var shape: E? = null
    val elements = emptyShaped<E> { shapeOf(shape) }.ToMutableList()
    var index by 0

    While(index LessThan size) {
        val element = init(index)

        shape = element
        elements += element
        index++
    }

    return elements.impl.let { it.array(it.operand) }
}

///////////////////////////////////////////////////////////////////////////
// Maps
///////////////////////////////////////////////////////////////////////////

// The value of the key, or the one the lambda gives, put in the map when it is given.
// Like Kotlin, a nullable value that is null takes the default too.
internal fun <R, K, V> BlockScope<R>.getOrElseLoop(
    map: MapReference<K, V>,
    key: K,
    put: MutableMapReference<K, V>?,
    defaultValue: BlockScope<R>.() -> V
): V {
    val found by map.impl.lookup(key)
    val stored = optionalOf(found).value
    var value by Variable(stored)

    val missing = when (stored) {
        is OptionalReferenceInternal<*> -> found.IsNull() Or stored.IsNull()
        else -> found.IsNull()
    }

    If(missing) {
        value = defaultValue()

        if (put != null) {
            put[key] = value
        }
    }

    return value
}

internal fun <R, K, V> BlockScope<R>.filterMapLoop(
    map: MapReference<K, V>,
    predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
): MapReference<K, V> {
    val result = map.impl.emptied().ToMutableMap()

    For(map) { _, entry ->
        If(predicate(entry)) {
            result[entry.key] = entry.value
        }
    }

    return result
}

// The values are built like the first value the transform gives.
internal fun <R, K, V, U> BlockScope<R>.mapValuesLoop(
    map: MapReference<K, V>,
    transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
): MapReference<K, U> {
    var shape: U? = null

    val result = emptyShapedMap<K, U>(map.impl.key) { element, firstField ->
        shapeOf(shape).readFrom(element, firstField)
    }.ToMutableMap()

    For(map) { _, entry ->
        val transformed = transform(entry)

        shape = transformed
        result[entry.key] = transformed
    }

    return result
}

// The keys are built like the first key the transform gives.
internal fun <R, K, V, U> BlockScope<R>.mapKeysLoop(
    map: MapReference<K, V>,
    transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
): MapReference<U, V> {
    var shape: U? = null

    val result = emptyShapedMap<U, V>(
        key = { element -> shapeOf(shape).readFrom(element) },
        value = map.impl.value
    ).ToMutableMap()

    For(map) { _, entry ->
        val transformed = transform(entry)

        shape = transformed
        result[transformed] = entry.value
    }

    return result
}

// The shape of the values a lambda gave. A lambda that never gives one, like one that always
// throws, gives what Kotlin types Nothing, which has no leaves, like Unit.
@Suppress("UNCHECKED_CAST")
private fun <T> shapeOf(shape: T?): T = shape ?: Unit as T

///////////////////////////////////////////////////////////////////////////
// More functions
///////////////////////////////////////////////////////////////////////////

// The first element whose key is the greatest or the least, the keys sorted on the server.
internal fun <R, T, K : TypedReference<Comparable<*>>> BlockScope<R>.bestByLoop(
    collection: CollectionReference<T>,
    selector: BlockScope<R>.(value: T) -> K,
    max: Boolean
): OptionalReference<T> {
    val keys = mapLoop(collection, selector)
    val best by collection.impl.getOrNull(keys.impl.bestIndex(max))

    return best
}

internal fun <R, T, K : TypedReference<Comparable<*>>> BlockScope<R>.bestOfLoop(
    collection: CollectionReference<T>,
    selector: BlockScope<R>.(value: T) -> K,
    max: Boolean
): K = required(mapLoop(collection, selector).impl.bestOrNull(max), EMPTY)

internal fun <R, N : NumberReference<N>> BlockScope<R>.averageLoop(
    collection: CollectionReference<N>
): DoubleReference {
    var total by 0.0

    For(collection) { _, value ->
        total += value.ToDouble()
    }

    return total / collection.Size.ToDouble()
}

// The first element starts the accumulator, the others are folded into it. The collection is not
// empty.
internal fun <R, S, T : S> BlockScope<R>.reduceLoop(
    collection: CollectionReference<T>,
    operation: BlockScope<R>.(accumulator: S, value: T) -> S
): S {
    var accumulator by Variable<S>(collection.impl.first())
    var index by 0

    For(collection) { _, value ->
        If(index GreaterThan Literal(0)) {
            accumulator = operation(accumulator, value)
        }

        index++
    }

    return accumulator
}

// Null for an empty collection.
internal fun <R, S, T : S> BlockScope<R>.reduceOrNullLoop(
    collection: CollectionReference<T>,
    operation: BlockScope<R>.(accumulator: S, value: T) -> S
): OptionalReference<S> {
    var accumulator by Variable<OptionalReference<S>>(collection.impl.firstOrNull())
    var index by 0

    For(collection) { _, value ->
        If(index GreaterThan Literal(0)) {
            accumulator = Optional(operation(accumulator.OrThrow(), value))
        }

        index++
    }

    return accumulator
}

// The elements are built like those of the first collection the transform gives.
internal fun <R, T, U> BlockScope<R>.flatMapLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(value: T) -> CollectionReference<U>
): ListReference<U> {
    var shape: CollectionReference<U>? = null

    val result = emptyShaped<U> {
        shapeOf(shape?.impl?.element { error("A sample element is never read") })
    }.ToMutableList()

    For(collection) { _, value ->
        val transformed = transform(value)

        shape = transformed
        result.AddAll(transformed)
    }

    return result
}

// The elements are built like the first value the transform gives.
internal fun <R, T, U> BlockScope<R>.mapNotNullLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(value: T) -> OptionalReference<U>
): ListReference<U> {
    var shape: U? = null
    val result = emptyShaped<U> { shapeOf(shape) }.ToMutableList()

    For(collection) { _, value ->
        val transformed by transform(value)

        shape = optionalOf(transformed).value

        If(transformed.IsNotNull()) {
            result += transformed.OrThrow()
        }
    }

    return result
}

internal fun <R, T> BlockScope<R>.forEachIndexedLoop(
    collection: CollectionReference<T>,
    action: BlockScope<R>.(index: IntReference, value: T) -> Unit
) {
    var index by 0

    For(collection) { _, value ->
        action(index, value)
        index++
    }
}

internal fun <R, T, U> BlockScope<R>.mapIndexedLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(index: IntReference, value: T) -> U
): ListReference<U> {
    var shape: U? = null
    val result = emptyShaped<U> { shapeOf(shape) }.ToMutableList()

    forEachIndexedLoop(collection) { index, value ->
        val transformed = transform(index, value)

        shape = transformed
        result += transformed
    }

    return result
}

internal fun <R, T> BlockScope<R>.filterIndexedLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(index: IntReference, value: T) -> BooleanReference
): ListReference<T> {
    val result = collection.impl.emptied().ToMutableList()

    forEachIndexedLoop(collection) { index, value ->
        If(predicate(index, value)) {
            result += value
        }
    }

    return result
}

internal fun <R, T, K> BlockScope<R>.distinctByLoop(
    collection: CollectionReference<T>,
    selector: BlockScope<R>.(value: T) -> K
): ListReference<T> {
    val keys = mapLoop(collection, selector)
    val distinct by collection.impl.distinctBy(keys.impl)

    return distinct
}

// Stops at the first element the predicate does not hold for.
internal fun <R, T> BlockScope<R>.takeWhileLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): ListReference<T> {
    val result = collection.impl.emptied().ToMutableList()

    For(collection) { control, value ->
        If(predicate(value).Not()) {
            control.Break()
        }

        result += value
    }

    return result
}

// The predicate is only read until it first fails.
internal fun <R, T> BlockScope<R>.dropWhileLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): ListReference<T> {
    val result = collection.impl.emptied().ToMutableList()
    var dropping by true

    For(collection) { _, value ->
        If(dropping) {
            dropping = predicate(value)
        }

        If(dropping.Not()) {
            result += value
        }
    }

    return result
}

internal fun <R, T> BlockScope<R>.partitionLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): PairReference<ListReference<T>, ListReference<T>> {
    val matching = collection.impl.emptied().ToMutableList()
    val others = collection.impl.emptied().ToMutableList()

    For(collection) { _, value ->
        val matched by predicate(value)

        If(matched) {
            matching += value
        }

        If(matched.Not()) {
            others += value
        }
    }

    return PairReferenceImpl(matching, others)
}

// Each group is a mutable list the map holds, which each element of its key is added to.
internal fun <R, T, K> BlockScope<R>.groupByLoop(
    collection: CollectionReference<T>,
    keySelector: BlockScope<R>.(value: T) -> K
): MapReference<K, ListReference<T>> {
    var shape: K? = null
    val group = collection.impl.emptied()

    val groups = emptyShapedMap<K, ListReference<T>>(
        key = { element -> shapeOf(shape).readFrom(element) },
        value = { element, firstField -> group.readFrom(element, firstField) }
    ).ToMutableMap()

    For(collection) { _, value ->
        val key = keySelector(value)
        shape = key

        val values = getOrElseLoop(groups, key, put = groups) { group.ToMutableList() }
        values.impl.mutableList(values.impl.operand).Add(value)
    }

    return groups
}

internal fun <R, T, K, V> BlockScope<R>.associateLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(value: T) -> PairReference<K, V>
): MapReference<K, V> {
    val associated by mapLoop(collection, transform).impl.toMap()
    return associated
}

internal const val EMPTY = "Collection is empty."
internal const val NO_MATCH = "Collection contains no element matching the predicate."
