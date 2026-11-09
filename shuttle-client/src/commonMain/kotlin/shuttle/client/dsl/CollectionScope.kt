@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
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
    // Mutable maps
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's mutableMapOf. A repeated key keeps its first place and its last value.
    public fun <K, V> MutableMapOf(
        first: Pair<K, V>,
        vararg rest: Pair<K, V>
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

    public fun <K, V> MutableMapReference<K, V>.PutAll(from: MapReference<K, V>)

    public fun <K, V> MutableMapReference<K, V>.Clear()

    public operator fun <K, V> MutableMapReference<K, V>.plusAssign(pair: Pair<K, V>)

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
    public fun <T> CollectionReference<T>.JoinToString(
        separator: StringReference = LiteralScopeImpl.Literal(", "),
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

    // Kotlin sums bytes and shorts to an Int. Convert them first, with Map { it.ToInt() }.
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
}
