package shuttle.client.field

import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.internal.session.FlowClosure
import shuttle.internal.session.Leaf
import shuttle.internal.session.decodeLeaf
import shuttle.internal.value.ResourceId
import shuttle.internal.value.ValueType
import shuttle.reference.SealedReference
import shuttle.adapter.SealedType
import shuttle.reference.HandleReference
import shuttle.handle.ServerHandle
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.TripleReferenceImpl
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.reference.TripleReference
import shuttle.reference.PairReference
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.adapter.Mapper
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.invocable.ReturnedFlows
import shuttle.client.compiler.reference.ArrayReferenceImpl
import shuttle.client.compiler.reference.ListReferenceImpl
import shuttle.client.compiler.reference.SetReferenceImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.transfer
import shuttle.client.compiler.reference.OptionalReferenceInternal
import shuttle.client.resource.SessionResourceHandle
import shuttle.client.session.ClientSession
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.client.compiler.reference.MapReferenceImpl
import shuttle.reference.SetReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.resource.ResourceHandle
import shuttle.transport.Reader
import shuttle.reference.BuiltinReference
import shuttle.client.adapter.BuiltinExporter

// Converts the received leaves of an export in the adapter order, leaving the leaves after it to
// the next one. The shapes of what it holds come from those of its execution, so the values that
// follow reuse them.
// A resource becomes a handle of the session, which only accepts its own.
// A flow collects through the program that returned it.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(
    leaves: Iterator<Leaf?>,
    session: ClientSession,
    flows: ReturnedFlows,
    shapes: Shapes,
    shape: Export = shapes.of(this)
): Output = LeafConverter(leaves, session::handle, flows, shapes).convert(shape)

// Same, for fault data, whose leaves carry their type and never hold resources.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeLeaves(reader: Reader): Output {
    val leaves = object : Iterator<Leaf?> {

        override fun hasNext(): Boolean = true

        override fun next(): Leaf? = reader.decodeLeaf()
    }

    val handle = { _: ResourceId -> error("A fault cannot hold a resource") }
    val converter = LeafConverter(leaves, handle, NoFlows, Shapes())

    return converter.convert(shape())
}

// An export holding no value, which only gives the shape of its twin.
internal fun <T> ExportDescriptor<T>.shape(): T = run { DecodingExporter<T> { null }.describe() }

// Faults hold no flows.
private object NoFlows : ReturnedFlows {

    override fun <T, O> flow(closure: FlowClosure, element: ExportAdapter<T, O>): Flow<O> =
        error("A fault cannot hold a flow")
}

private fun ClientSession.handle(id: ResourceId): ResourceHandle<*> =
    SessionResourceHandle<Any>(id, this)

///////////////////////////////////////////////////////////////////////////
// Decoded values
///////////////////////////////////////////////////////////////////////////

// A decoded leaf. Each leaf of a decoded export is a reference over one, so the export fits a
// program twin, which holds references, as well as any other twin. It never enters a program.
private class DecodedOperand(val value: Any?) : Operand {

    override fun emit(block: Block<*>) = error("A decoded value never enters a program")
}

// Builds an export of decoded values, decoding each leaf in the adapter order.
private class DecodingExporter<Export>(private val leaf: (ValueType<*>) -> Any?) :
    BuiltinExporter<Export> {

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T =
        adapter.run { DecodingExporter<T>(leaf).describe() }

    override fun <A, B> exportPair(
        property: KProperty1<Export, PairReference<A, B>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>
    ): PairReference<A, B> = PairReferenceImpl(
        first.run { DecodingExporter<A>(leaf).describe() },
        second.run { DecodingExporter<B>(leaf).describe() }
    )

    override fun <A, B, C> exportTriple(
        property: KProperty1<Export, TripleReference<A, B, C>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>,
        third: ExportAdapter<C, *>
    ): TripleReference<A, B, C> = TripleReferenceImpl(
        first.run { DecodingExporter<A>(leaf).describe() },
        second.run { DecodingExporter<B>(leaf).describe() },
        third.run { DecodingExporter<C>(leaf).describe() }
    )

    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = FlowReferenceImpl(DecodedOperand(leaf(ValueType.OfFlow))) {
        error("A decoded flow never enters a program")
    }

    // The group, then the value decoded from the typed leaves it holds.
    override fun <T> exportGeneric(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T {
        val group = leaf(ValueType.OfSealed) as Leaf.OfSealed?
        val leaves = group?.leaves.orEmpty().iterator()
        val inner = { _: ValueType<*> -> if (leaves.hasNext()) leaves.next()?.value else null }

        return adapter.run { DecodingExporter<T>(inner).describe() }
    }

    override fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M> {
        val value = leaf(ValueType.OfSealed)
        return SealedReferenceImpl(DecodedOperand(value), nullable = false, type)
    }

    override fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?> {
        val value = leaf(ValueType.nullable(ValueType.OfSealed))
        return SealedReferenceImpl(DecodedOperand(value), nullable = true, type)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, P>,
        type: BuiltinType<*, P>
    ): P = type(DecodedOperand(leaf(type.valueType)))

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, OptionalReference<P>>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> {
        val value = leaf(ValueType.nullable(type.valueType))
        return OptionalReferenceImpl.of(type, DecodedOperand(value))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    // The decoded id stands for a resource of any type.
    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = ResourceReferenceImpl(DecodedOperand(leaf(ValueType.OfResource)))

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = error(HANDLE_TO_CLIENT)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: TransferAdapter<*, P>
    ): CompositeReference<T, M> {
        val inner = transfer.run { DecodingExporter<P>(leaf).describe() }
        return CompositeReferenceImpl(inner, mapper)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, then the model, whose leaves are all nullable.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> {
        val presence = DecodedOperand(leaf(NullableBoolean))
        val nullableLeaf = { type: ValueType<*> -> leaf(type.orNullable()) }
        val model = adapter.run { DecodingExporter<T>(nullableLeaf).describe() }

        return OptionalReferenceImpl.presence(presence, model)
    }

    // The decoded elements, each the typed leaves of an element, converted with the collection.
    private fun <T, C> decodedCollection(
        valueType: ValueType.Elements,
        kind: (Operand, (ElementHandle) -> T) -> C
    ): C = kind(DecodedOperand(leaf(valueType))) {
        error("A decoded collection never enters a program")
    }

    override fun <T> exportList(
        property: KProperty1<Export, ListReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ListReference<T> = decodedCollection(ValueType.OfList, ::ListReferenceImpl)

    override fun <T> exportSet(
        property: KProperty1<Export, SetReference<T>>,
        adapter: ExportAdapter<T, *>
    ): SetReference<T> = decodedCollection(ValueType.OfSet, ::SetReferenceImpl)

    override fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T> = decodedCollection(ValueType.OfList, ::ArrayReferenceImpl)

    override fun <K, V> exportMap(
        property: KProperty1<Export, MapReference<K, V>>,
        key: ExportAdapter<K, *>,
        value: ExportAdapter<V, *>
    ): MapReference<K, V> = MapReferenceImpl(
        operand = DecodedOperand(leaf(ValueType.OfMap)),
        key = { error("A decoded map never enters a program") },
        value = { _, _ -> error("A decoded map never enters a program") }
    )
}

// Converts received leaves in the adapter order. Since convert() asks for the fields of a model in
// the order describe() lays them out, each value reads the next leaf, whatever reference of the
// shape it is asked for. The shape of an element or a case is built once per decoded value.
private class LeafConverter(
    private val leaves: Iterator<Leaf?>,
    private val handle: (ResourceId) -> ResourceHandle<*>,
    private val flows: ReturnedFlows,
    private val shapes: Shapes
) : Converter {

    private fun nextLeaf(): Leaf? = leaves.next()

    @Suppress("UNCHECKED_CAST")
    private fun <T> next(): T = nextLeaf()?.value as T

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O =
        adapter.run { convert(this@modelValue) }

    override fun <A, B, AO, BO> PairReference<A, B>.pairValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>
    ): Pair<AO, BO> = Pair(impl.first.modelValue(first), impl.second.modelValue(second))

    // The adapter of its case converts the leaves of that case.
    override fun <M> SealedReference<M>.sealedValue(type: SealedType<M>): M =
        caseValue(type, nextLeaf() as Leaf.OfSealed)

    override fun <M> SealedReference<M?>.optionalSealedValue(type: SealedType<M>): M? =
        (nextLeaf() as Leaf.OfSealed?)?.let { caseValue(type, it) }

    // The cases follow each other from the first.
    @Suppress("UNCHECKED_CAST")
    private fun <M> caseValue(type: SealedType<M>, leaf: Leaf.OfSealed): M {
        val case = type.cases.getOrNull(leaf.case - type.cases.first().index)
            ?.takeIf { it.index == leaf.case }
            ?: error("The server sent case ${leaf.case}, which is not one of the sealed class")

        val adapter = case.adapter as? ExportAdapter<Any?, *>
            ?: error("${case.type.simpleName} is not received from the server")

        return adapter.decodedFrom(leaf.leaves) as M
    }

    // A collection read as a flow came whole, its elements are known already.
    override fun <T, O> FlowReference<T>.flowValue(adapter: ExportAdapter<T, O>): Flow<O> =
        when (val leaf = nextLeaf()) {
            is Leaf.OfFlow -> flows.flow(leaf.closure, adapter)
            is Leaf.OfList -> leaf.elements.map { adapter.decodedFrom(it) }.asFlow()
            is Leaf.OfSet -> leaf.elements.map { adapter.decodedFrom(it) }.asFlow()
            else -> error("The server sent a ${leaf?.let { it::class.simpleName }} leaf for a flow")
        }

    override fun <A, B, C, AO, BO, CO> TripleReference<A, B, C>.tripleValue(
        first: ExportAdapter<A, AO>,
        second: ExportAdapter<B, BO>,
        third: ExportAdapter<C, CO>
    ): Triple<AO, BO, CO> = Triple(
        impl.first.modelValue(first),
        impl.second.modelValue(second),
        impl.third.modelValue(third)
    )

    override val BooleanReference.booleanValue: Boolean
        get() = next()

    override val ByteReference.byteValue: Byte
        get() = next()

    override val ShortReference.shortValue: Short
        get() = next()

    override val IntReference.intValue: Int
        get() = next()

    override val LongReference.longValue: Long
        get() = next()

    override val FloatReference.floatValue: Float
        get() = next()

    override val DoubleReference.doubleValue: Double
        get() = next()

    override val CharReference.charValue: Char
        get() = next()

    override val StringReference.stringValue: String
        get() = next()

    override val ByteArrayReference.byteArrayValue: ByteArray
        get() = next()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override val OptionalReference<BooleanReference>.optionalBooleanValue: Boolean?
        get() = next()

    override val OptionalReference<ByteReference>.optionalByteValue: Byte?
        get() = next()

    override val OptionalReference<ShortReference>.optionalShortValue: Short?
        get() = next()

    override val OptionalReference<IntReference>.optionalIntValue: Int?
        get() = next()

    override val OptionalReference<LongReference>.optionalLongValue: Long?
        get() = next()

    override val OptionalReference<FloatReference>.optionalFloatValue: Float?
        get() = next()

    override val OptionalReference<DoubleReference>.optionalDoubleValue: Double?
        get() = next()

    override val OptionalReference<CharReference>.optionalCharValue: Char?
        get() = next()

    override val OptionalReference<StringReference>.optionalStringValue: String?
        get() = next()

    override val OptionalReference<ByteArrayReference>.optionalByteArrayValue: ByteArray?
        get() = next()

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override val <T> ResourceReference<T>.resourceValue: ResourceHandle<T>
        get() = handle(next()) as ResourceHandle<T>

    override val <T> HandleReference<T>.handleValue: ServerHandle<T>
        get() = error(HANDLE_TO_CLIENT)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override fun <T, M : Mapper<*, *>, X, P> CompositeReference<T, M>.compositeValue(
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): T {
        val inner = this.transfer as P
        return mapper.unmap(transfer.run { convert(inner) })
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The leaves of an absent model read as null, and are read past.
    @Suppress("UNCHECKED_CAST")
    override fun <T, O> OptionalReference<T>.optionalModelValue(
        adapter: ExportAdapter<T, O>
    ): O? {
        val optional = this as OptionalReferenceInternal<T>

        if (next<Boolean?>() != null) {
            return adapter.run { convert(optional.value) }
        }

        val _ = adapter.run { DecodingExporter<T> { val _ = nextLeaf(); null }.describe() }
        return null
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    // The group of a value of a type parameter: its leaves, converted like a value of their own.
    // An absent value has no leaf, so they read as null.
    override fun <T, O> T.genericValue(adapter: ExportAdapter<T, O>): O {
        val group = (nextLeaf() as Leaf.OfSealed?)?.leaves.orEmpty()
        val converter = LeafConverter(Padded(group), handle, flows, shapes)

        return adapter.run { converter.convert(this@genericValue) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // List
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> ListReference<T>.listValue(adapter: ExportAdapter<T, O>): List<O> =
        elements(adapter)

    override fun <T, O> SetReference<T>.setValue(adapter: ExportAdapter<T, O>): Set<O> =
        next<List<List<Leaf?>>>().mapTo(LinkedHashSet()) { adapter.decodedFrom(it) }

    override fun <T, O> ArrayReference<T>.arrayValue(adapter: ExportAdapter<T, O>): List<O> =
        elements(adapter)

    // Each entry is the leaves of its key, then those of its value.
    override fun <K, V, KO, VO> MapReference<K, V>.mapValue(
        key: ExportAdapter<K, KO>,
        value: ExportAdapter<V, VO>
    ): Map<KO, VO> = next<List<Pair<List<Leaf?>, List<Leaf?>>>>().associate { (keys, values) ->
        key.decodedFrom(keys) to value.decodedFrom(values)
    }

    private fun <T, O> elements(adapter: ExportAdapter<T, O>): List<O> =
        next<List<List<Leaf?>>>().map { element -> adapter.decodedFrom(element) }

    // The leaves of an element or a case, converted like a value of their own through the shape of
    // their adapter.
    private fun <T, O> ExportAdapter<T, O>.decodedFrom(leaves: List<Leaf?>): O =
        LeafConverter(leaves.iterator(), handle, flows, shapes).convert(shapes.of(this))
}

// The shapes of the values an execution converts, by adapter, each built once. An adapter built
// anew at each conversion, like one a generic adapter makes from its argument, would grow them, so
// they start over past a bound.
internal class Shapes {

    private val shapes = HashMap<ExportAdapter<*, *>, Any?>()

    @Suppress("UNCHECKED_CAST")
    fun <T> of(adapter: ExportAdapter<T, *>): T {
        if (shapes.size >= MAX_SHAPES) {
            shapes.clear()
        }

        return shapes.getOrPut(adapter) { adapter.shape() } as T
    }
}

// The leaves of a group, then nulls, since an absent value of a type parameter has no leaf.
private class Padded(private val leaves: List<Leaf?>) : Iterator<Leaf?> {

    private var next = 0

    override fun hasNext(): Boolean = true

    override fun next(): Leaf? = leaves.getOrNull(next++)
}

private const val MAX_SHAPES = 64
private const val HANDLE_TO_CLIENT = "A handle never leaves the server"
