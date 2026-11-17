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
import shuttle.client.dsl.reference.ComparatorReference
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
import shuttle.reference.PairReference
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.NumberReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.TypedReference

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

    // Replaces the byte at the index, like Kotlin's bytes[index] = value. A function filling an
    // array the program passes writes the same array.
    public fun ByteArrayReference.Set(index: IntReference, value: ByteReference)

    public operator fun ByteArrayReference.set(index: IntReference, value: ByteReference)

    public operator fun ByteArrayReference.set(index: Int, value: ByteReference)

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

    public fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.Sort()

    public fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.SortDescending()

    public fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T> ArrayReference<T>.SortWith(comparator: ComparatorReference<T>)

    public fun <E> ArrayReference<E>.Reverse()

    public fun <E> MutableListReference<E>.Fill(element: E)

    public fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.Sort()

    public fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.SortDescending()

    public fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    public fun <T> MutableListReference<T>.SortWith(comparator: ComparatorReference<T>)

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

    ///////////////////////////////////////////////////////////////////////////
    // Predicates
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Searching
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Aggregates
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Transformations
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Grouping
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Into a destination
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections by predicate
    ///////////////////////////////////////////////////////////////////////////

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

    ///////////////////////////////////////////////////////////////////////////
    // Maps
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Maps into a destination
    ///////////////////////////////////////////////////////////////////////////

}
