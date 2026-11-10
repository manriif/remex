@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.reference.CharReference
import kotlin.jvm.JvmName
import shuttle.client.dsl.reference.StringBuilderReference
import shuttle.reference.SetReference
import shuttle.reference.DoubleReference
import shuttle.reference.ShortReference
import shuttle.reference.ByteReference
import shuttle.client.dsl.reference.MutableEntryReference
import shuttle.client.compiler.reference.view
import shuttle.client.compiler.reference.impl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
import shuttle.reference.PairReference
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.NumberReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

// What a block does with collections, now, like Kotlin statements.
// A mutable collection is made once, so every use changes the same one. A lambda runs in the
// block, like the lambda of a Kotlin inline function, so it may Return from the program.
// A result is read where it is given, so later changes of the collection do not reach it.
@BlockDsl
public interface CollectionScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's arrayOf, the elements in order.
    public fun <E> ArrayOf(first: E, vararg rest: E): ArrayReference<E>

    // Like Kotlin's mutableListOf. The adapter gives the type of the elements of an empty one.
    public fun <E> MutableListOf(first: E, vararg rest: E): MutableListReference<E>

    public fun <T, E> MutableListOf(adapter: ReferenceImportAdapter<T, E>): MutableListReference<E>

    public fun <E> MutableSetOf(first: E, vararg rest: E): MutableSetReference<E>

    public fun <T, E> MutableSetOf(adapter: ReferenceImportAdapter<T, E>): MutableSetReference<E>

    // A copy of the collection, not of its elements.
    public fun <E> CollectionReference<E>.ToMutableList(): MutableListReference<E>

    public fun <E> ArrayReference<E>.ToMutableList(): MutableListReference<E>

    public fun <E> CollectionReference<E>.ToMutableSet(): MutableSetReference<E>

    public fun <E> ArrayReference<E>.ToMutableSet(): MutableSetReference<E>

    // Like Kotlin's Array(size) { index -> element }. The elements are built like the first one.
    public fun <E> Array(
        size: IntReference,
        init: @BlockDsl BlockScope<Return>.(index: IntReference) -> E
    ): ArrayReference<E>

    // An empty array, the adapter giving the type of the elements.
    public fun <T, E> ArrayOf(adapter: ReferenceImportAdapter<T, E>): ArrayReference<E>

    // New arrays, like Kotlin's copyOf and plus.
    public fun <E> ArrayReference<E>.CopyOf(): ArrayReference<E>

    // A new array of the elements, like Kotlin's toTypedArray, or toIntArray and the others for a
    // collection of builtins.
    public fun <E> CollectionReference<E>.ToTypedArray(): ArrayReference<E>

    public fun StringReference.ToCharArray(): ArrayReference<CharReference>

    public fun <E> ArrayReference<E>.Plus(element: E): ArrayReference<E>

    public operator fun <E> ArrayReference<E>.plus(element: E): ArrayReference<E> = Plus(element)

    public fun <E> ArrayReference<E>.Plus(elements: CollectionReference<E>): ArrayReference<E>

    public operator fun <E> ArrayReference<E>.plus(
        elements: CollectionReference<E>
    ): ArrayReference<E> = Plus(elements)

    public fun <E> ArrayReference<E>.Plus(elements: ArrayReference<E>): ArrayReference<E>

    public operator fun <E> ArrayReference<E>.plus(
        elements: ArrayReference<E>
    ): ArrayReference<E> = Plus(elements)

    // Replaces the element at the index, like Kotlin's array[index] = value.
    public fun <E> ArrayReference<E>.Set(index: IntReference, value: E)

    public operator fun <E> ArrayReference<E>.set(index: IntReference, value: E)

    public operator fun <E> ArrayReference<E>.set(index: Int, value: E)

    // Always true for a list. A set adds an element when absent, at the end.
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.Add(element: E): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.AddAll(
        elements: CollectionReference<E>
    ): BooleanReference

    // Removes the first occurrence.
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.Remove(element: E): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RemoveAll(
        elements: CollectionReference<E>
    ): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RetainAll(
        elements: CollectionReference<E>
    ): BooleanReference

    public fun <E> MutableCollectionReference<E>.Clear()

    public operator fun <E> MutableCollectionReference<E>.plusAssign(element: E)

    public operator fun <E> MutableCollectionReference<E>.plusAssign(
        elements: CollectionReference<E>
    )

    public operator fun <E> MutableCollectionReference<E>.minusAssign(element: E)

    public operator fun <E> MutableCollectionReference<E>.minusAssign(
        elements: CollectionReference<E>
    )

    ///////////////////////////////////////////////////////////////////////////
    // Mutable lists
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> MutableListReference<E>.Add(index: IntReference, element: E)

    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.RemoveAt(index: IntReference): E

    // Gives the element it replaced.
    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.Set(index: IntReference, element: E): E

    public operator fun <E> MutableListReference<E>.set(index: IntReference, element: E)

    public operator fun <E> MutableListReference<E>.set(index: Int, element: E)

    ///////////////////////////////////////////////////////////////////////////
    // In place
    ///////////////////////////////////////////////////////////////////////////

    // An array or a mutable list changes its own elements, like Kotlin's fill, sort and reverse.

    public fun <E> ArrayReference<E>.Fill(element: E)

    public fun <B : BuiltinReference<B>> ArrayReference<B>.Sort()

    public fun <B : BuiltinReference<B>> ArrayReference<B>.SortDescending()

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <E> ArrayReference<E>.Reverse()

    public fun <E> MutableListReference<E>.Fill(element: E)

    public fun <B : BuiltinReference<B>> MutableListReference<B>.Sort()

    public fun <B : BuiltinReference<B>> MutableListReference<B>.SortDescending()

    public fun <T, K : BuiltinReference<K>> MutableListReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T, K : BuiltinReference<K>> MutableListReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <E> MutableListReference<E>.Reverse()

    ///////////////////////////////////////////////////////////////////////////
    // Mutable maps
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's mutableMapOf. A repeated key keeps its first place and its last value.
    public fun <K, V> MutableMapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MutableMapReference<K, V>

    // An empty map, the adapters giving the types of the keys and the values.
    public fun <KT, K, VT, V> MutableMapOf(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>
    ): MutableMapReference<K, V>

    // A copy of the map, not of its keys and values.
    public fun <K, V> MapReference<K, V>.ToMutableMap(): MutableMapReference<K, V>

    // A present key keeps its place. Gives the value it replaced, or null.
    @IgnorableReturnValue
    public fun <K, V> MutableMapReference<K, V>.Put(key: K, value: V): OptionalReference<V>

    public operator fun <K, V> MutableMapReference<K, V>.set(key: K, value: V)

    // Gives the value it removed, or null.
    @IgnorableReturnValue
    public fun <K, V> MutableMapReference<K, V>.Remove(key: K): OptionalReference<V>

    // Replaces the value of the entry in its map, like Kotlin's setValue. Gives the value it
    // replaced.
    @IgnorableReturnValue
    public fun <K, V> MutableEntryReference<K, V>.SetValue(value: V): V

    public fun <K, V> MutableMapReference<K, V>.PutAll(from: MapReference<K, V>)

    public fun <K, V> MutableMapReference<K, V>.Clear()

    public operator fun <K, V> MutableMapReference<K, V>.plusAssign(pair: PairReference<K, V>)

    public operator fun <K, V> MutableMapReference<K, V>.plusAssign(map: MapReference<K, V>)

    public operator fun <K, V> MutableMapReference<K, V>.minusAssign(key: K)

    ///////////////////////////////////////////////////////////////////////////
    // Transformations
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, R> CollectionReference<T>.Map(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> R
    ): ListReference<R>

    public fun <T> CollectionReference<T>.Filter(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T>

    public fun <T> CollectionReference<T>.ForEach(
        action: @BlockDsl BlockScope<Return>.(value: T) -> Unit
    )

    public fun <T, R> CollectionReference<T>.Fold(
        initial: R,
        operation: @BlockDsl BlockScope<Return>.(accumulator: R, value: T) -> R
    ): R

    // Each element is written like its ToString, unless the transform writes it.
    public fun <T> CollectionReference<T>.JoinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        transform: (@BlockDsl BlockScope<Return>.(value: T) -> StringReference)? = null
    ): StringReference = JoinToString(
        separator = LiteralScopeImpl.Literal(separator),
        prefix = LiteralScopeImpl.Literal(prefix),
        postfix = LiteralScopeImpl.Literal(postfix),
        transform = transform
    )

    // Each element is written like its ToString, unless the transform writes it.
    // The separator has no default, so a call without arguments takes the overload above.
    public fun <T> CollectionReference<T>.JoinToString(
        separator: StringReference,
        prefix: StringReference = LiteralScopeImpl.Literal(""),
        postfix: StringReference = LiteralScopeImpl.Literal(""),
        transform: (@BlockDsl BlockScope<Return>.(value: T) -> StringReference)? = null
    ): StringReference

    ///////////////////////////////////////////////////////////////////////////
    // Predicates
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin, the search stops at the first element that decides.
    public fun <T> CollectionReference<T>.Any(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference

    public fun <T> CollectionReference<T>.All(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference

    public fun <T> CollectionReference<T>.None(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference

    public fun <T> CollectionReference<T>.Count(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference

    public fun <T> CollectionReference<T>.Find(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    // Bytes and shorts sum to an Int, through the overloads below.
    public fun <N : NumberReference<N>> CollectionReference<N>.Sum(): N

    // An empty collection throws NoSuchElementException, like Kotlin.
    public fun <N : NumberReference<N>> CollectionReference<N>.Max(): N

    public fun <N : NumberReference<N>> CollectionReference<N>.Min(): N

    ///////////////////////////////////////////////////////////////////////////
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

    // A stable sort by the key the selector gives each element.
    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.SortedBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T>

    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.SortedByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Searching
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin, a missing element throws NoSuchElementException.
    public fun <T> CollectionReference<T>.First(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): T

    public fun <T> CollectionReference<T>.FirstOrNull(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T>

    public fun <T> CollectionReference<T>.Last(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): T

    public fun <T> CollectionReference<T>.LastOrNull(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T>

    // -1 when no element matches.
    public fun <T> CollectionReference<T>.IndexOfFirst(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference

    public fun <T> CollectionReference<T>.IndexOfLast(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference

    // The first element whose key is the greatest or the least.
    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): T

    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxByOrNull(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): OptionalReference<T>

    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): T

    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinByOrNull(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): OptionalReference<T>

    // The greatest or the least key.
    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): K

    public fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): K

    ///////////////////////////////////////////////////////////////////////////
    // Aggregates
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin, bytes and shorts sum to an Int.
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("SumBytes")
    public fun CollectionReference<ByteReference>.Sum(): IntReference

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("SumShorts")
    public fun CollectionReference<ShortReference>.Sum(): IntReference

    public fun <T, N : NumberReference<N>> CollectionReference<T>.SumOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> N
    ): N

    // NaN for an empty collection, like Kotlin.
    public fun <N : NumberReference<N>> CollectionReference<N>.Average(): DoubleReference

    // An empty collection throws NoSuchElementException.
    public fun <T> CollectionReference<T>.Reduce(
        operation: @BlockDsl BlockScope<Return>.(accumulator: T, value: T) -> T
    ): T

    ///////////////////////////////////////////////////////////////////////////
    // Transformations
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, R> CollectionReference<T>.FlatMap(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> CollectionReference<R>
    ): ListReference<R>

    // The values the transform gives that are not null.
    public fun <T, R> CollectionReference<T>.MapNotNull(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> OptionalReference<R>
    ): ListReference<R>

    public fun <T, R> CollectionReference<T>.MapIndexed(
        transform: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> R
    ): ListReference<R>

    public fun <T> CollectionReference<T>.FilterIndexed(
        predicate: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> BooleanReference
    ): ListReference<T>

    public fun <T> CollectionReference<T>.ForEachIndexed(
        action: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> Unit
    )

    // The elements whose key is seen first.
    public fun <T, K> CollectionReference<T>.DistinctBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T>

    public fun <T> CollectionReference<T>.TakeWhile(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T>

    public fun <T> CollectionReference<T>.DropWhile(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T>

    // The elements the predicate holds for, then the others.
    public fun <T> CollectionReference<T>.Partition(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): PairReference<ListReference<T>, ListReference<T>>

    public fun <T, R, V> CollectionReference<T>.Zip(
        other: CollectionReference<R>,
        transform: @BlockDsl BlockScope<Return>.(a: T, b: R) -> V
    ): ListReference<V>

    ///////////////////////////////////////////////////////////////////////////
    // Grouping
    ///////////////////////////////////////////////////////////////////////////

    // Lists of the elements of each key, in order of first occurrence.
    public fun <T, K> CollectionReference<T>.GroupBy(
        keySelector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): MapReference<K, ListReference<T>>

    // Like Kotlin, a repeated key keeps its first place and takes the last value.
    public fun <T, K, V> CollectionReference<T>.Associate(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> PairReference<K, V>
    ): MapReference<K, V>

    public fun <T, K> CollectionReference<T>.AssociateBy(
        keySelector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): MapReference<K, T>

    public fun <T, V> CollectionReference<T>.AssociateWith(
        valueSelector: @BlockDsl BlockScope<Return>.(value: T) -> V
    ): MapReference<T, V>

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections by predicate
    ///////////////////////////////////////////////////////////////////////////

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RemoveAll(
        predicate: @BlockDsl BlockScope<Return>.(value: E) -> BooleanReference
    ): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RetainAll(
        predicate: @BlockDsl BlockScope<Return>.(value: E) -> BooleanReference
    ): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.AddAll(
        elements: ArrayReference<E>
    ): BooleanReference

    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.AddAll(
        index: IntReference,
        elements: CollectionReference<E>
    ): BooleanReference

    public fun <E> MutableListReference<E>.Shuffle()

    public fun <E> ArrayReference<E>.Shuffle()

    ///////////////////////////////////////////////////////////////////////////
    // Builders
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's buildList, the adapter giving the type of the elements.
    public fun <T, E> BuildList(
        adapter: ReferenceImportAdapter<T, E>,
        builder: @BlockDsl BlockScope<Return>.(list: MutableListReference<E>) -> Unit
    ): ListReference<E>

    public fun <T, E> BuildSet(
        adapter: ReferenceImportAdapter<T, E>,
        builder: @BlockDsl BlockScope<Return>.(set: MutableSetReference<E>) -> Unit
    ): SetReference<E>

    public fun <KT, K, VT, V> BuildMap(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>,
        builder: @BlockDsl BlockScope<Return>.(map: MutableMapReference<K, V>) -> Unit
    ): MapReference<K, V>

    public fun BuildString(
        builder: @BlockDsl BlockScope<Return>.(text: StringBuilderReference) -> Unit
    ): StringReference

    // Appends the text of the value, like Kotlin's append.
    public fun StringBuilderReference.Append(value: OptionalReference<*>)

    public fun StringBuilderReference.Append(value: String)

    ///////////////////////////////////////////////////////////////////////////
    // Arrays
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's, the functions of collections read an array as a list.

    public fun <T, R> ArrayReference<T>.Map(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> R
    ): ListReference<R> = impl.view().Map(transform)

    public fun <T> ArrayReference<T>.Filter(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T> = impl.view().Filter(predicate)

    public fun <T> ArrayReference<T>.ForEach(
        action: @BlockDsl BlockScope<Return>.(value: T) -> Unit
    ): Unit = impl.view().ForEach(action)

    public fun <T, R> ArrayReference<T>.Fold(
        initial: R,
        operation: @BlockDsl BlockScope<Return>.(accumulator: R, value: T) -> R
    ): R = impl.view().Fold(initial, operation)

    public fun <T> ArrayReference<T>.JoinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        transform: (@BlockDsl BlockScope<Return>.(value: T) -> StringReference)? = null
    ): StringReference = impl.view().JoinToString(separator, prefix, postfix, transform)

    public fun <T> ArrayReference<T>.JoinToString(
        separator: StringReference,
        prefix: StringReference = LiteralScopeImpl.Literal(""),
        postfix: StringReference = LiteralScopeImpl.Literal(""),
        transform: (@BlockDsl BlockScope<Return>.(value: T) -> StringReference)? = null
    ): StringReference = impl.view().JoinToString(separator, prefix, postfix, transform)

    public fun <T> ArrayReference<T>.Any(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference = impl.view().Any(predicate)

    public fun <T> ArrayReference<T>.All(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference = impl.view().All(predicate)

    public fun <T> ArrayReference<T>.None(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): BooleanReference = impl.view().None(predicate)

    public fun <T> ArrayReference<T>.Count(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference = impl.view().Count(predicate)

    public fun <T> ArrayReference<T>.Find(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T> = impl.view().Find(predicate)

    public fun <N : NumberReference<N>> ArrayReference<N>.Sum(): N = impl.view().Sum()

    public fun <N : NumberReference<N>> ArrayReference<N>.Max(): N = impl.view().Max()

    public fun <N : NumberReference<N>> ArrayReference<N>.Min(): N = impl.view().Min()

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortedBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T> = impl.view().SortedBy(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortedByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T> = impl.view().SortedByDescending(selector)

    public fun <N : NumberReference<N>> ArrayReference<N>.Average(): DoubleReference =
        impl.view().Average()

    public fun <T> ArrayReference<T>.First(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): T = impl.view().First(predicate)

    public fun <T> ArrayReference<T>.FirstOrNull(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T> = impl.view().FirstOrNull(predicate)

    public fun <T> ArrayReference<T>.Last(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): T = impl.view().Last(predicate)

    public fun <T> ArrayReference<T>.LastOrNull(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): OptionalReference<T> = impl.view().LastOrNull(predicate)

    public fun <T> ArrayReference<T>.IndexOfFirst(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference = impl.view().IndexOfFirst(predicate)

    public fun <T> ArrayReference<T>.IndexOfLast(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): IntReference = impl.view().IndexOfLast(predicate)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MaxBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): T = impl.view().MaxBy(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MaxByOrNull(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): OptionalReference<T> = impl.view().MaxByOrNull(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MinBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): T = impl.view().MinBy(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MinByOrNull(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): OptionalReference<T> = impl.view().MinByOrNull(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MaxOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): K = impl.view().MaxOf(selector)

    public fun <T, K : BuiltinReference<K>> ArrayReference<T>.MinOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): K = impl.view().MinOf(selector)

    public fun <T, N : NumberReference<N>> ArrayReference<T>.SumOf(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> N
    ): N = impl.view().SumOf(selector)

    public fun <T> ArrayReference<T>.Reduce(
        operation: @BlockDsl BlockScope<Return>.(accumulator: T, value: T) -> T
    ): T = impl.view().Reduce(operation)

    public fun <T, R> ArrayReference<T>.FlatMap(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> CollectionReference<R>
    ): ListReference<R> = impl.view().FlatMap(transform)

    public fun <T, R> ArrayReference<T>.MapNotNull(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> OptionalReference<R>
    ): ListReference<R> = impl.view().MapNotNull(transform)

    public fun <T, R> ArrayReference<T>.MapIndexed(
        transform: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> R
    ): ListReference<R> = impl.view().MapIndexed(transform)

    public fun <T> ArrayReference<T>.FilterIndexed(
        predicate: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> BooleanReference
    ): ListReference<T> = impl.view().FilterIndexed(predicate)

    public fun <T> ArrayReference<T>.ForEachIndexed(
        action: @BlockDsl BlockScope<Return>.(index: IntReference, value: T) -> Unit
    ): Unit = impl.view().ForEachIndexed(action)

    public fun <T, K> ArrayReference<T>.DistinctBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): ListReference<T> = impl.view().DistinctBy(selector)

    public fun <T> ArrayReference<T>.TakeWhile(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T> = impl.view().TakeWhile(predicate)

    public fun <T> ArrayReference<T>.DropWhile(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): ListReference<T> = impl.view().DropWhile(predicate)

    public fun <T> ArrayReference<T>.Partition(
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): PairReference<ListReference<T>, ListReference<T>> = impl.view().Partition(predicate)

    public fun <T, K> ArrayReference<T>.GroupBy(
        keySelector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): MapReference<K, ListReference<T>> = impl.view().GroupBy(keySelector)

    public fun <T, K, V> ArrayReference<T>.Associate(
        transform: @BlockDsl BlockScope<Return>.(value: T) -> PairReference<K, V>
    ): MapReference<K, V> = impl.view().Associate(transform)

    public fun <T, K> ArrayReference<T>.AssociateBy(
        keySelector: @BlockDsl BlockScope<Return>.(value: T) -> K
    ): MapReference<K, T> = impl.view().AssociateBy(keySelector)

    public fun <T, V> ArrayReference<T>.AssociateWith(
        valueSelector: @BlockDsl BlockScope<Return>.(value: T) -> V
    ): MapReference<T, V> = impl.view().AssociateWith(valueSelector)

    public fun <T, R, V> ArrayReference<T>.Zip(
        other: CollectionReference<R>,
        transform: @BlockDsl BlockScope<Return>.(a: T, b: R) -> V
    ): ListReference<V> = impl.view().Zip(other, transform)

    ///////////////////////////////////////////////////////////////////////////
    // Maps
    ///////////////////////////////////////////////////////////////////////////

    // The value of the key, or the one the lambda gives when the map has no such key.
    public fun <K, V> MapReference<K, V>.GetOrElse(
        key: K,
        defaultValue: @BlockDsl BlockScope<Return>.() -> V
    ): V

    // The value of the key, or the one the lambda gives, put for the key first.
    public fun <K, V> MutableMapReference<K, V>.GetOrPut(
        key: K,
        defaultValue: @BlockDsl BlockScope<Return>.() -> V
    ): V

    public fun <K, V> MapReference<K, V>.ForEach(
        action: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> Unit
    )

    // A list of what the transform gives for each entry.
    public fun <K, V, R> MapReference<K, V>.Map(
        transform: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): ListReference<R>

    // A new map, with the same keys and the values the transform gives.
    public fun <K, V, R> MapReference<K, V>.MapValues(
        transform: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): MapReference<K, R>

    // A new map, with the keys the transform gives. A repeated key takes the last value.
    public fun <K, V, R> MapReference<K, V>.MapKeys(
        transform: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): MapReference<R, V>

    // New maps of the entries the predicate holds for, or does not.
    public fun <K, V> MapReference<K, V>.Filter(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): MapReference<K, V>

    public fun <K, V> MapReference<K, V>.FilterNot(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): MapReference<K, V>

    public fun <K, V> MapReference<K, V>.FilterKeys(
        predicate: @BlockDsl BlockScope<Return>.(key: K) -> BooleanReference
    ): MapReference<K, V>

    public fun <K, V> MapReference<K, V>.FilterValues(
        predicate: @BlockDsl BlockScope<Return>.(value: V) -> BooleanReference
    ): MapReference<K, V>

    // Like Kotlin, a missing key throws NoSuchElementException.
    public fun <K, V> MapReference<K, V>.GetValue(key: K): V

    public fun <K, V, R> MapReference<K, V>.MapNotNull(
        transform: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> OptionalReference<R>
    ): ListReference<R>

    // The first entry whose key is the greatest or the least.
    public fun <K, V, R : BuiltinReference<R>> MapReference<K, V>.MaxBy(
        selector: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    public fun <K, V, R : BuiltinReference<R>> MapReference<K, V>.MaxByOrNull(
        selector: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): OptionalReference<Map.Entry<K, V>>

    public fun <K, V, R : BuiltinReference<R>> MapReference<K, V>.MinBy(
        selector: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    public fun <K, V, R : BuiltinReference<R>> MapReference<K, V>.MinByOrNull(
        selector: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> R
    ): OptionalReference<Map.Entry<K, V>>

    // Like Kotlin, the search stops at the first entry that decides.
    public fun <K, V> MapReference<K, V>.Any(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference

    public fun <K, V> MapReference<K, V>.All(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference

    public fun <K, V> MapReference<K, V>.None(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): BooleanReference

    public fun <K, V> MapReference<K, V>.Count(
        predicate: @BlockDsl BlockScope<Return>.(entry: Map.Entry<K, V>) -> BooleanReference
    ): IntReference
}
