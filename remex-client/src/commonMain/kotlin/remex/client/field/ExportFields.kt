package remex.client.field

import remex.adapter.ExportAdapter
import remex.adapter.ExportDescriptor
import remex.adapter.InOutAdapter
import remex.adapter.Mapper
import remex.adapter.SealedType
import remex.client.adapter.BuiltinExporter
import remex.client.adapter.ExporterImpl
import remex.client.adapter.NullableForm
import remex.client.adapter.nullableFormOf
import remex.client.adapter.nullableOf
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.PairReferenceImpl
import remex.client.compiler.reference.TripleReferenceImpl
import remex.client.compiler.reference.flatModelOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.modelOf
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.StreamPullOperand
import remex.client.compiler.reference.presenceOf
import remex.client.compiler.reference.transferOf
import remex.client.compiler.variable.VariableRegistry
import remex.client.fault.CatchableImpl
import remex.client.toShortChecking
import remex.internal.instruction.PullExceptionInstruction
import remex.internal.value.ValueType
import remex.reference.ArrayReference
import remex.reference.BuiltinReference
import remex.reference.CompositeReference
import remex.reference.FlowReference
import remex.reference.HandleReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.Reference
import remex.reference.ResourceReference
import remex.reference.SealedReference
import remex.reference.SetReference
import remex.reference.TripleReference
import kotlin.reflect.KProperty1

/**
 * Receives each exported field and gives the operand that reads it.
 */
internal fun interface ExportFields<Root> {

    fun add(path: String, valueType: ValueType<*>, getter: FieldGetter<Root, Reference?>): Operand

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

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

/**
 * Each field reads its leaf from the throwable when used, as this fault.
 */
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

/**
 * An export read field by field from the handle of an element, like the element of a list.
 */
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

/**
 * The leaves of an export in the adapter order, read from its fields.
 * Below an absent nullable model, the export and its leaves are null.
 */
internal fun <T> ExportDescriptor<T>.leaves(export: T): List<Reference?> = buildList {
    val _ = LeafExporter(export, this).describe()
}

private class LeafExporter<Export>(
    private val export: Export?,
    private val leaves: MutableList<Reference?>
) : BuiltinExporter<Export> {

    @Suppress("UNCHECKED_CAST")
    private fun <V> get(property: KProperty1<Export, V>): V = export?.let(property::get) as V

    private fun <P : Reference> leaf(property: KProperty1<Export, P>): P =
        get(property).also(leaves::add)

    override fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, P>,
        type: BuiltinType<*, P>
    ): P = leaf(property)

    override fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, OptionalReference<P>>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = leaf(property)

    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T {
        val model = get(property)
        val _ = adapter.run { LeafExporter(model, leaves).describe() }
        return model
    }

    // A builtin is its own optional, and so is a value that takes the null itself, whose leaves
    // come alone.
    @Suppress("UNCHECKED_CAST")
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = when (val form = nullableFormOf(adapter)) {
        is NullableForm.Builtin -> exportModel(property, nullableOf(form.adapter))

        is NullableForm.Itself -> {
            val value = get(property)
            val inner = form.adapter as ExportAdapter<Any?, *>
            val _ = inner.run { LeafExporter<Any?>(flatModelOf(value), leaves).describe() }

            value
        }

        NullableForm.Presence -> exportPresent(property, adapter, given = false)
    }

    override fun <T> exportDefaulted(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = exportPresent(property, adapter, given = true)

    // The presence, then the leaves of the model. A given defaulted field is present even when
    // null.
    private fun <T> exportPresent(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>,
        given: Boolean
    ): OptionalReference<T> {
        val value = get(property)
        leaves.add(presenceOf(value, given))

        @Suppress("UNCHECKED_CAST")
        val _ = adapter.run { LeafExporter(modelOf(value) as T, leaves).describe() }

        return value
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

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

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    // Null below an absent nullable model.
    private fun <A, B> partsOf(pair: PairReference<A, B>?): PairReferenceImpl<A, B>? = pair?.impl

    private fun <A, B, C> partsOf(
        triple: TripleReference<A, B, C>?
    ): TripleReferenceImpl<A, B, C>? = triple?.impl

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

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M> = leaf(property)

    override fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?> = leaf(property)

    // The leaves of a composite are those of its transfer.
    @Suppress("UNCHECKED_CAST")
    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: InOutAdapter<*, P>
    ): CompositeReference<T, M> {
        val composite = get(property)
        val _ = transfer.run { LeafExporter(transferOf(composite) as P, leaves).describe() }
        return composite
    }
}
