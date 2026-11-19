package shuttle.client.compiler.block

import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.flow.ExpressionInternal.Companion.impl
import shuttle.client.compiler.range.impl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CollectionReferenceImpl
import shuttle.client.compiler.reference.StringBuilderImpl
import shuttle.client.compiler.reference.add
import shuttle.client.compiler.reference.addAll
import shuttle.client.compiler.reference.append
import shuttle.client.compiler.reference.chars
import shuttle.client.compiler.reference.clear
import shuttle.client.compiler.reference.concat
import shuttle.client.compiler.reference.copy
import shuttle.client.compiler.reference.created
import shuttle.client.compiler.reference.createdArray
import shuttle.client.compiler.reference.createdMap
import shuttle.client.compiler.reference.emptyList
import shuttle.client.compiler.reference.emptyMap
import shuttle.client.compiler.reference.fill
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.insertAll
import shuttle.client.compiler.reference.listOfElements
import shuttle.client.compiler.reference.mapOfEntries
import shuttle.client.compiler.reference.mutable
import shuttle.client.compiler.reference.optional
import shuttle.client.compiler.reference.put
import shuttle.client.compiler.reference.putAll
import shuttle.client.compiler.reference.remove
import shuttle.client.compiler.reference.removeAll
import shuttle.client.compiler.reference.removeAt
import shuttle.client.compiler.reference.replace
import shuttle.client.compiler.reference.replaceAll
import shuttle.client.compiler.reference.retainAll
import shuttle.client.compiler.reference.reversed
import shuttle.client.compiler.reference.shuffle
import shuttle.client.compiler.reference.sorted
import shuttle.client.compiler.reference.toMutableList
import shuttle.client.compiler.reference.toMutableMap
import shuttle.client.compiler.reference.toMutableSet
import shuttle.client.compiler.reference.view
import shuttle.client.compiler.reference.write
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.ComparatorReference
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableEntryReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
import shuttle.client.dsl.reference.StringBuilderReference
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.internal.value.ValueType.OfString
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.OptionalReference
import shuttle.reference.PairReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.TypedReference

// The collections a block scope makes and changes.
internal interface CollectionScopeImpl<R : Any> : ScopeContext<R> {

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> ArrayOf(first: E, vararg rest: E): ArrayReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.createdArray(scopeBlock)
    }

    override fun <E> Array(
        size: IntReference,
        init: BlockScope<R>.(index: IntReference) -> E
    ): ArrayReference<E> = notClosed { arrayLoop(size, init) }

    override fun <T, E> ArrayOf(adapter: ReferenceImportAdapter<T, E>): ArrayReference<E> =
        notClosed { emptyList(adapter).createdArray(scopeBlock) }

    override fun <E> CollectionReference<E>.ToTypedArray(): ArrayReference<E> = notClosed {
        impl.copy().impl.createdArray(scopeBlock)
    }

    override fun StringReference.ToCharArray(): ArrayReference<CharReference> = notClosed {
        chars().impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.CopyOf(): ArrayReference<E> = notClosed {
        impl.copy().impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Plus(element: E): ArrayReference<E> = notClosed {
        impl.append(element).impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Plus(
        elements: CollectionReference<E>
    ): ArrayReference<E> = notClosed { impl.concat(elements).impl.createdArray(scopeBlock) }

    override fun <E> ArrayReference<E>.Plus(elements: ArrayReference<E>): ArrayReference<E> =
        notClosed { impl.concat(elements.impl.view()).impl.createdArray(scopeBlock) }

    override fun <E> MutableListOf(first: E, vararg rest: E): MutableListReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.created(scopeBlock)
    }

    override fun <T, E> MutableListOf(
        adapter: ReferenceImportAdapter<T, E>
    ): MutableListReference<E> = notClosed { emptyList(adapter).created(scopeBlock) }

    override fun <E> MutableSetOf(first: E, vararg rest: E): MutableSetReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.toMutableSet(scopeBlock)
    }

    override fun <T, E> MutableSetOf(
        adapter: ReferenceImportAdapter<T, E>
    ): MutableSetReference<E> = notClosed { emptyList(adapter).toMutableSet(scopeBlock) }

    override fun <E> CollectionReference<E>.ToMutableList(): MutableListReference<E> = notClosed {
        impl.toMutableList(scopeBlock)
    }

    override fun <E> ArrayReference<E>.ToMutableList(): MutableListReference<E> = notClosed {
        impl.toMutableList(scopeBlock)
    }

    override fun <E> CollectionReference<E>.ToMutableSet(): MutableSetReference<E> = notClosed {
        impl.toMutableSet(scopeBlock)
    }

    override fun <E> ArrayReference<E>.ToMutableSet(): MutableSetReference<E> = notClosed {
        impl.toMutableSet(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Set(index: IntReference, value: E) = notClosed {
        impl.write(scopeBlock, index, value)
    }

    override fun <E> ArrayReference<E>.set(index: IntReference, value: E) = Set(index, value)

    override fun <E> ArrayReference<E>.set(index: Int, value: E) = Set(Literal(index), value)

    override fun ByteArrayReference.Set(index: IntReference, value: ByteReference) = notClosed {
        impl.write(scopeBlock, index, value)
    }

    override fun ByteArrayReference.set(index: IntReference, value: ByteReference) =
        Set(index, value)

    override fun ByteArrayReference.set(index: Int, value: ByteReference) =
        Set(Literal(index), value)

    override fun <E> MutableCollectionReference<E>.Add(element: E): BooleanReference = notClosed {
        mutable.add(scopeBlock, element)
    }

    override fun <E> MutableCollectionReference<E>.AddAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.addAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.Remove(element: E): BooleanReference =
        notClosed { impl.remove(scopeBlock, element) }

    override fun <E> MutableCollectionReference<E>.RemoveAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.removeAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.RetainAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.retainAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.Clear() = notClosed { impl.clear(scopeBlock) }

    override fun <E> MutableCollectionReference<E>.plusAssign(element: E) {
        val _ = Add(element)
    }

    override fun <E> MutableCollectionReference<E>.plusAssign(elements: CollectionReference<E>) {
        val _ = AddAll(elements)
    }

    override fun <E> MutableCollectionReference<E>.minusAssign(element: E) {
        val _ = Remove(element)
    }

    override fun <E> MutableCollectionReference<E>.minusAssign(elements: CollectionReference<E>) {
        val _ = RemoveAll(elements)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable lists
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> MutableListReference<E>.Add(index: IntReference, element: E) = notClosed {
        impl.add(scopeBlock, index, element)
    }

    override fun <E> MutableListReference<E>.RemoveAt(index: IntReference): E = notClosed {
        impl.removeAt(scopeBlock, index)
    }

    override fun <E> MutableListReference<E>.Set(index: IntReference, element: E): E = notClosed {
        impl.replace(scopeBlock, index, element)
    }

    override fun <E> MutableListReference<E>.set(index: IntReference, element: E) {
        val _ = Set(index, element)
    }

    override fun <E> MutableListReference<E>.set(index: Int, element: E) {
        val _ = Set(Literal(index), element)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable maps
    ///////////////////////////////////////////////////////////////////////////

    override fun <K, V> MutableMapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MutableMapReference<K, V> = notClosed {
        mapOfEntries(listOf(first) + rest).impl.createdMap(scopeBlock)
    }

    override fun <KT, K, VT, V> MutableMapOf(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>
    ): MutableMapReference<K, V> = notClosed { emptyMap(key, value).createdMap(scopeBlock) }

    override fun <K, V> MapReference<K, V>.ToMutableMap(): MutableMapReference<K, V> =
        notClosed { impl.toMutableMap(scopeBlock) }

    override fun <K, V> MutableMapReference<K, V>.Put(key: K, value: V): OptionalReference<V> =
        notClosed { impl.put(scopeBlock, key, value) }

    override fun <K, V> MutableMapReference<K, V>.set(key: K, value: V) {
        val _ = Put(key, value)
    }

    override fun <K, V> MutableMapReference<K, V>.Remove(key: K): OptionalReference<V> =
        notClosed { impl.remove(scopeBlock, key) }

    override fun <K, V> MutableEntryReference<K, V>.SetValue(value: V): V = notClosed {
        val entry = impl
        entry.map.put(scopeBlock, entry.key, value).optional.OrThrow()
    }

    override fun <K, V> MutableMapReference<K, V>.PutAll(from: MapReference<K, V>) = notClosed {
        impl.putAll(scopeBlock, from.impl)
    }

    override fun <K, V> MutableMapReference<K, V>.Clear() = notClosed { impl.clear(scopeBlock) }

    override fun <K, V> MutableMapReference<K, V>.plusAssign(pair: PairReference<K, V>) {
        val _ = Put(pair.First, pair.Second)
    }

    override fun <K, V> MutableMapReference<K, V>.plusAssign(map: MapReference<K, V>) = PutAll(map)

    override fun <K, V> MutableMapReference<K, V>.minusAssign(key: K) {
        val _ = Remove(key)
    }

    ///////////////////////////////////////////////////////////////////////////
    // In place
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> ArrayReference<E>.Fill(element: E) = notClosed {
        impl.fill(scopeBlock, element)
    }

    override fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.Sort() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = false).impl)
    }

    override fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.SortDescending() {
        notClosed {
            impl.replaceAll(scopeBlock, impl.sorted(descending = true).impl)
        }
    }

    override fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = false) }

    override fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortByDescending(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = true) }

    override fun <T> ArrayReference<T>.SortWith(comparator: ComparatorReference<T>) = notClosed {
        sortWithInPlace(impl, comparator)
    }

    override fun <E> ArrayReference<E>.Reverse() = notClosed {
        impl.replaceAll(scopeBlock, impl.reversed().impl)
    }

    override fun <E> MutableListReference<E>.Fill(element: E) = notClosed {
        impl.fill(scopeBlock, element)
    }

    override fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.Sort() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = false).impl)
    }

    override fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.SortDescending() {
        notClosed {
            impl.replaceAll(scopeBlock, impl.sorted(descending = true).impl)
        }
    }

    override fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = false) }

    override fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortByDescending(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = true) }

    override fun <T> MutableListReference<T>.SortWith(comparator: ComparatorReference<T>) =
        notClosed { sortWithInPlace(impl, comparator) }

    override fun <E> MutableListReference<E>.Reverse() = notClosed {
        impl.replaceAll(scopeBlock, impl.reversed().impl)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections by predicate
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> MutableCollectionReference<E>.AddAll(
        elements: ArrayReference<E>
    ): BooleanReference = notClosed { AddAll(elements.impl.view()) }

    override fun <E> MutableListReference<E>.AddAll(
        index: IntReference,
        elements: CollectionReference<E>
    ) = notClosed { impl.insertAll(scopeBlock, index, elements.impl) }

    override fun <E> MutableListReference<E>.Shuffle() = notClosed { impl.shuffle(scopeBlock) }

    override fun <E> ArrayReference<E>.Shuffle() = notClosed { impl.shuffle(scopeBlock) }

    ///////////////////////////////////////////////////////////////////////////
    // Builders
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, E> BuildList(
        adapter: ReferenceImportAdapter<T, E>,
        builder: BlockScope<R>.(list: MutableListReference<E>) -> Unit
    ): ListReference<E> = notClosed { MutableListOf(adapter).also { builder(it) } }

    override fun <T, E> BuildSet(
        adapter: ReferenceImportAdapter<T, E>,
        builder: BlockScope<R>.(set: MutableSetReference<E>) -> Unit
    ): SetReference<E> = notClosed { MutableSetOf(adapter).also { builder(it) } }

    override fun <KT, K, VT, V> BuildMap(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>,
        builder: BlockScope<R>.(map: MutableMapReference<K, V>) -> Unit
    ): MapReference<K, V> = notClosed { MutableMapOf(key, value).also { builder(it) } }

    override fun BuildString(
        builder: BlockScope<R>.(text: StringBuilderReference) -> Unit
    ): StringReference = notClosed {
        val text = scopeBlock.variables.createLocal("text", OfString, temporary = true)

        Literal("").impl.operand.emit(scopeBlock)
        text.store(scopeBlock)
        builder(StringBuilderImpl(text))

        BuiltinType.String(text)
    }

    override fun StringBuilderReference.Append(value: OptionalReference<*>) = notClosed {
        val text = impl.text

        BuiltinType.String(text).impl.Plus(value).impl.operand.emit(scopeBlock)
        text.store(scopeBlock)
    }

    override fun StringBuilderReference.Append(value: String) = Append(Literal(value))

    ///////////////////////////////////////////////////////////////////////////
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

    // Sorts the elements by the keys the selector gives, then writes them back in that order.
    private fun <T, K : TypedReference<Comparable<*>>> sortInPlace(
        target: CollectionReferenceImpl<T>,
        selector: BlockScope<R>.(value: T) -> K,
        descending: Boolean
    ) {
        val sorted = sortedByLoop(target.list(target.operand), selector, descending)
        target.replaceAll(scopeBlock, sorted.impl)
    }

    // Sorts the elements in the order of the comparator, then writes them back in that order.
    private fun <T> sortWithInPlace(
        target: CollectionReferenceImpl<T>,
        comparator: ComparatorReference<T>
    ) {
        val sorted = sortedWithLoop(target.list(target.operand), comparator)
        target.replaceAll(scopeBlock, sorted.impl)
    }
}
