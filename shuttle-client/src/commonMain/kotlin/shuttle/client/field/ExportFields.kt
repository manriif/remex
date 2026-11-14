package shuttle.client.field

import shuttle.reference.SealedReference
import shuttle.adapter.SealedType
import shuttle.reference.FlowReference
import shuttle.reference.HandleReference
import shuttle.client.compiler.reference.TripleReferenceImpl
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.client.compiler.reference.impl
import shuttle.reference.TripleReference
import shuttle.reference.PairReference
import kotlin.reflect.KProperty1
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.adapter.Exporter
import shuttle.adapter.TransferAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.operand.StreamPullOperand
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.fault.CatchableImpl
import shuttle.adapter.Mapper
import shuttle.instruction.PullExceptionInstruction
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.SetReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.toShortChecking
import shuttle.value.ValueType

// Receives each exported field and gives the operand that reads it.
internal fun interface ExportFields<Root> {

    fun add(path: String, valueType: ValueType<*>, getter: FieldGetter<Root, Reference?>): Operand

    companion object {

        // Into new locals, which the invocable writes before returning.
        fun <Root> locals(
            registry: VariableRegistry,
            exports: MutableList<ExportField<Root>>
        ) = ExportFields { path, valueType, getter ->
            registry.createLocal(path, valueType, temporary = true).also { variable ->
                exports += ExportField(getter, variable)
            }
        }
    }
}

// Each field reads its leaf from the throwable when used, as this fault.
internal fun <T> CatchableImpl<*, T>.pulledFrom(throwable: Operand): T {
    var field = 0

    val fields = ExportFields<T> { _, _, _ ->
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(namespace, identifier, index))
        }
    }

    return ExporterImpl(FieldGetter.self(), fields).use { scope ->
        exportDescriptor.run { scope.describe() }
    }
}

// An export read field by field from the handle of an element, like the element of a list.
internal fun <T> ExportAdapter<T, *>.pulledFrom(element: ElementHandle, firstField: Int = 0): T {
    var field = firstField

    val fields = ExportFields<T> { _, _, _ ->
        val index = field++.toShortChecking { "Reached the maximum number of fields" }
        StreamPullOperand(element, index)
    }

    return ExporterImpl(FieldGetter.self(), fields).use { scope ->
        run { scope.describe() }
    }
}

// The leaves of an export in the adapter order, read from its fields.
// Below an absent nullable model, the export and its leaves are null.
internal fun <T> ExportDescriptor<T>.leaves(export: T): List<Reference?> = buildList {
    val _ = LeafExporter(export, this).describe()
}

private class LeafExporter<Export>(
    private val export: Export?,
    private val leaves: MutableList<Reference?>
) : Exporter<Export> {

    @Suppress("UNCHECKED_CAST")
    private fun <V> get(property: KProperty1<Export, V>): V = export?.let(property::get) as V

    private fun <P : Reference> leaf(property: KProperty1<Export, P>): P =
        get(property).also(leaves::add)

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T {
        val model = get(property)
        val _ = adapter.run { LeafExporter(model, leaves).describe() }
        return model
    }

    override fun <A, B> exportPair(
        property: KProperty1<Export, PairReference<A, B>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>
    ): PairReference<A, B> {
        val pair = get(property)
        val parts = partsOf(pair)

        val _ = first.run { LeafExporter(parts?.first, leaves).describe() }
        val _ = second.run { LeafExporter(parts?.second, leaves).describe() }
        return pair
    }

    override fun <A, B, C> exportTriple(
        property: KProperty1<Export, TripleReference<A, B, C>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>,
        third: ExportAdapter<C, *>
    ): TripleReference<A, B, C> {
        val triple = get(property)
        val parts = partsOf(triple)

        val _ = first.run { LeafExporter(parts?.first, leaves).describe() }
        val _ = second.run { LeafExporter(parts?.second, leaves).describe() }
        val _ = third.run { LeafExporter(parts?.third, leaves).describe() }
        return triple
    }

    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = leaf(property)

    override fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M> = leaf(property)

    override fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?> = leaf(property)

    // Null below an absent nullable model.
    private fun <A, B> partsOf(pair: PairReference<A, B>?): PairReferenceImpl<A, B>? = pair?.impl

    private fun <A, B, C> partsOf(
        triple: TripleReference<A, B, C>?
    ): TripleReferenceImpl<A, B, C>? = triple?.impl

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun exportBoolean(property: KProperty1<Export, BooleanReference>): BooleanReference =
        leaf(property)

    override fun exportByte(property: KProperty1<Export, ByteReference>): ByteReference =
        leaf(property)

    override fun exportShort(property: KProperty1<Export, ShortReference>): ShortReference =
        leaf(property)

    override fun exportInt(property: KProperty1<Export, IntReference>): IntReference =
        leaf(property)

    override fun exportLong(property: KProperty1<Export, LongReference>): LongReference =
        leaf(property)

    override fun exportFloat(property: KProperty1<Export, FloatReference>): FloatReference =
        leaf(property)

    override fun exportDouble(property: KProperty1<Export, DoubleReference>): DoubleReference =
        leaf(property)

    override fun exportChar(property: KProperty1<Export, CharReference>): CharReference =
        leaf(property)

    override fun exportString(property: KProperty1<Export, StringReference>): StringReference =
        leaf(property)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayReference>
    ): ByteArrayReference = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference> = leaf(property)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference> = leaf(property)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference> = leaf(property)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference> = leaf(property)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference> = leaf(property)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference> = leaf(property)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference> = leaf(property)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference> = leaf(property)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference> = leaf(property)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = leaf(property)

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The leaves of a composite are those of its transfer.
    @Suppress("UNCHECKED_CAST")
    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: TransferAdapter<*, P>
    ): CompositeReference<T, M> {
        val composite = get(property)
        val _ = transfer.run { LeafExporter(transferOf(composite) as P, leaves).describe() }
        return composite
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, then the leaves of the model.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> {
        val value = get(property)
        leaves.add(presenceOf(value))

        @Suppress("UNCHECKED_CAST")
        val _ = adapter.run { LeafExporter(modelOf(value) as T, leaves).describe() }

        return value
    }

    override fun <T> exportList(
        property: KProperty1<Export, ListReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ListReference<T> = leaf(property)

    override fun <T> exportSet(
        property: KProperty1<Export, SetReference<T>>,
        adapter: ExportAdapter<T, *>
    ): SetReference<T> = leaf(property)

    override fun <K, V> exportMap(
        property: KProperty1<Export, MapReference<K, V>>,
        key: ExportAdapter<K, *>,
        value: ExportAdapter<V, *>
    ): MapReference<K, V> = leaf(property)

    override fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T> = leaf(property)
}
