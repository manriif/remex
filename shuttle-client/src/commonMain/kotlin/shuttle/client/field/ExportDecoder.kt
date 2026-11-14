package shuttle.client.field

import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.client.compiler.reference.namesOf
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
import shuttle.adapter.Exporter
import shuttle.adapter.Mapper
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.HasOperand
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
import shuttle.client.dsl.reference.OptionalReferenceInternal
import shuttle.client.resource.SessionResourceHandle
import shuttle.client.session.ClientSession
import shuttle.codec.decode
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
import shuttle.reference.Reference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.resource.ResourceHandle
import shuttle.session.FlowClosure
import shuttle.session.Leaf
import shuttle.session.decodeLeaf
import shuttle.transport.Reader
import shuttle.value.ResourceId
import shuttle.value.ValueType
import shuttle.reference.BuiltinReference

private fun <Export, Output> ExportAdapter<Export, Output>.decodeOutput(
    handle: (ResourceId) -> ResourceHandle<*>,
    flows: ReturnedFlows,
    leaf: (ValueType<*>) -> Any?
): Output {
    val export = DecodingExporter<Export>(leaf).describe()
    return with(DecodedConverter(handle, flows)) { convert(export) }
}

// Decodes the leaves of an export in the adapter order, then converts the export.
// A resource becomes a handle of the session, which only accepts its own.
// A flow collects through the program that returned it.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(
    reader: Reader,
    session: ClientSession,
    flows: ReturnedFlows
): Output = decodeOutput(handle = session::handle, flows = flows, leaf = { it.decode(reader) })

// Same, for a collected element, whose leaves carry their type.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeElement(
    reader: Reader,
    session: ClientSession,
    flows: ReturnedFlows
): Output = decodeOutput(
    handle = session::handle,
    flows = flows,
    leaf = { reader.decodeLeaf()?.value }
)

// Same, for fault data, which never holds resources.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeLeaves(
    reader: Reader
): Output = decodeOutput(
    handle = { error("A fault cannot hold a resource") },
    flows = NoFlows,
    leaf = { reader.decodeLeaf()?.value }
)

// Faults hold no flows.
private object NoFlows : ReturnedFlows {

    override fun <T, O> flow(closure: FlowClosure, element: ExportAdapter<T, O>): Flow<O> =
        error("A fault cannot hold a flow")
}

private fun ClientSession.handle(id: ResourceId): ResourceHandle<*> {
    check(id.session == resourceSession) {
        "The server sent a resource of another connection"
    }

    return SessionResourceHandle<Any>(id, this)
}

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
    Exporter<Export> {

    private fun <P : BuiltinReference<P>> decoded(type: BuiltinType<*, P>): P =
        type(DecodedOperand(leaf(type.valueType)))

    private fun <P : BuiltinReference<P>> optional(type: BuiltinType<*, P>): OptionalReference<P> {
        val value = leaf(ValueType.nullable(type.valueType))
        return OptionalReferenceImpl.of(type, DecodedOperand(value))
    }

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

    override fun exportBoolean(property: KProperty1<Export, BooleanReference>): BooleanReference =
        decoded(BuiltinType.Boolean)

    override fun exportByte(property: KProperty1<Export, ByteReference>): ByteReference =
        decoded(BuiltinType.Byte)

    override fun exportShort(property: KProperty1<Export, ShortReference>): ShortReference =
        decoded(BuiltinType.Short)

    override fun exportInt(property: KProperty1<Export, IntReference>): IntReference =
        decoded(BuiltinType.Int)

    override fun exportLong(property: KProperty1<Export, LongReference>): LongReference =
        decoded(BuiltinType.Long)

    override fun exportFloat(property: KProperty1<Export, FloatReference>): FloatReference =
        decoded(BuiltinType.Float)

    override fun exportDouble(property: KProperty1<Export, DoubleReference>): DoubleReference =
        decoded(BuiltinType.Double)

    override fun exportChar(property: KProperty1<Export, CharReference>): CharReference =
        decoded(BuiltinType.Char)

    override fun exportString(property: KProperty1<Export, StringReference>): StringReference =
        decoded(BuiltinType.String)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayReference>
    ): ByteArrayReference = decoded(BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference> = optional(BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference> = optional(BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference> = optional(BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference> = optional(BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference> = optional(BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference> = optional(BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference> = optional(BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference> = optional(BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference> = optional(BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference> = optional(BuiltinType.ByteArray)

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
        return CompositeReferenceImpl(inner, namesOf(mapper))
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

private class DecodedConverter(
    private val handle: (ResourceId) -> ResourceHandle<*>,
    private val flows: ReturnedFlows
) : Converter {

    @Suppress("UNCHECKED_CAST")
    private fun <T> Reference.decoded(): T {
        val operand = (this as HasOperand).operand as DecodedOperand
        return operand.value as T
    }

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
        caseValue(type, decoded())

    override fun <M> SealedReference<M?>.optionalSealedValue(type: SealedType<M>): M? =
        decoded<Leaf.OfSealed?>()?.let { caseValue(type, it) }

    @Suppress("UNCHECKED_CAST")
    private fun <M> caseValue(type: SealedType<M>, leaf: Leaf.OfSealed): M {
        val case = type.cases.firstOrNull { it.index == leaf.case }
            ?: error("The server sent case ${leaf.case}, which is not one of the sealed class")

        val adapter = case.adapter as? ExportAdapter<Any?, *>
            ?: error("${case.type.simpleName} is not received from the server")

        return adapter.decodedFrom(leaf.leaves) as M
    }

    // A collection read as a flow came whole, its elements are known already.
    override fun <T, O> FlowReference<T>.flowValue(adapter: ExportAdapter<T, O>): Flow<O> =
        when (val leaf = decoded<Leaf>()) {
            is Leaf.OfFlow -> flows.flow(leaf.closure, adapter)
            is Leaf.OfList -> leaf.elements.map { adapter.decodedFrom(it) }.asFlow()
            is Leaf.OfSet -> leaf.elements.map { adapter.decodedFrom(it) }.asFlow()
            else -> error("The server sent a ${leaf::class.simpleName} leaf for a flow")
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
        get() = decoded()

    override val ByteReference.byteValue: Byte
        get() = decoded()

    override val ShortReference.shortValue: Short
        get() = decoded()

    override val IntReference.intValue: Int
        get() = decoded()

    override val LongReference.longValue: Long
        get() = decoded()

    override val FloatReference.floatValue: Float
        get() = decoded()

    override val DoubleReference.doubleValue: Double
        get() = decoded()

    override val CharReference.charValue: Char
        get() = decoded()

    override val StringReference.stringValue: String
        get() = decoded()

    override val ByteArrayReference.byteArrayValue: ByteArray
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override val OptionalReference<BooleanReference>.optionalBooleanValue: Boolean?
        get() = decoded()

    override val OptionalReference<ByteReference>.optionalByteValue: Byte?
        get() = decoded()

    override val OptionalReference<ShortReference>.optionalShortValue: Short?
        get() = decoded()

    override val OptionalReference<IntReference>.optionalIntValue: Int?
        get() = decoded()

    override val OptionalReference<LongReference>.optionalLongValue: Long?
        get() = decoded()

    override val OptionalReference<FloatReference>.optionalFloatValue: Float?
        get() = decoded()

    override val OptionalReference<DoubleReference>.optionalDoubleValue: Double?
        get() = decoded()

    override val OptionalReference<CharReference>.optionalCharValue: Char?
        get() = decoded()

    override val OptionalReference<StringReference>.optionalStringValue: String?
        get() = decoded()

    override val OptionalReference<ByteArrayReference>.optionalByteArrayValue: ByteArray?
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override val <T> ResourceReference<T>.resourceValue: ResourceHandle<T>
        get() = handle(decoded()) as ResourceHandle<T>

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

    @Suppress("UNCHECKED_CAST")
    override fun <T, O> OptionalReference<T>.optionalModelValue(
        adapter: ExportAdapter<T, O>
    ): O? {
        val optional = this as OptionalReferenceInternal<T>
        val present = optional.decoded<Boolean?>() != null

        return if (present) adapter.run { convert(optional.value) } else null
    }

    ///////////////////////////////////////////////////////////////////////////
    // List
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> ListReference<T>.listValue(adapter: ExportAdapter<T, O>): List<O> =
        elements(adapter)

    override fun <T, O> SetReference<T>.setValue(adapter: ExportAdapter<T, O>): Set<O> =
        elements(adapter).toSet()

    override fun <T, O> ArrayReference<T>.arrayValue(adapter: ExportAdapter<T, O>): List<O> =
        elements(adapter)

    // Each entry is the leaves of its key, then those of its value.
    override fun <K, V, KO, VO> MapReference<K, V>.mapValue(
        key: ExportAdapter<K, KO>,
        value: ExportAdapter<V, VO>
    ): Map<KO, VO> = decoded<List<Pair<List<Leaf?>, List<Leaf?>>>>().associate { (keys, values) ->
        key.decodedFrom(keys) to value.decodedFrom(values)
    }

    private fun <T, O> Reference.elements(adapter: ExportAdapter<T, O>): List<O> =
        decoded<List<List<Leaf?>>>().map { element -> adapter.decodedFrom(element) }

    private fun <T, O> ExportAdapter<T, O>.decodedFrom(leaves: List<Leaf?>): O {
        val next = leaves.iterator()
        return decodeOutput(handle, flows) { next.next()?.value }
    }
}

private const val HANDLE_TO_CLIENT = "A handle never leaves the server"
