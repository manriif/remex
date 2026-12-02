package remex.client.field

import remex.adapter.ExportAdapter
import remex.adapter.InOutAdapter
import remex.adapter.Mapper
import remex.adapter.SealedType
import remex.client.adapter.BuiltinExporter
import remex.client.adapter.NullableForm
import remex.client.adapter.nullableFormOf
import remex.client.adapter.nullableOf
import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.ArrayReferenceImpl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.CompositeReferenceImpl
import remex.client.compiler.reference.FlowReferenceImpl
import remex.client.compiler.reference.ListReferenceImpl
import remex.client.compiler.reference.MapReferenceImpl
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.PairReferenceImpl
import remex.client.compiler.reference.ResourceReferenceImpl
import remex.client.compiler.reference.SealedReferenceImpl
import remex.client.compiler.reference.SetReferenceImpl
import remex.client.compiler.reference.TripleReferenceImpl
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.toShortChecking
import remex.internal.session.Layout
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
import remex.reference.ResourceReference
import remex.reference.SealedReference
import remex.reference.SetReference
import remex.reference.TripleReference
import kotlin.reflect.KProperty1

/**
 * Lays out the leaves of an export in the adapter order, one layout per leaf, like the client reads
 * a received export. A collection, a map, a sealed value or a flow points to the elements it holds.
 */
internal class LayoutExporter<Export>(
    private val layouts: LayoutBuilder,
    private val leaves: MutableList<Layout>
) : BuiltinExporter<Export> {

    private fun <R> leaf(layout: Layout, twin: R): R {
        leaves += layout
        return twin
    }

    private fun <T> nested(adapter: ExportAdapter<T, *>): T =
        adapter.run { LayoutExporter<T>(layouts, leaves).describe() }

    override fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, P>,
        type: BuiltinType<*, P>
    ): P = leaf(Layout.Value(type.valueType, nullable = false), type(LaidOut))

    override fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, OptionalReference<P>>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> =
        leaf(Layout.Value(type.valueType, nullable = true), OptionalReferenceImpl.of(type, LaidOut))

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = error("A handle never leaves the server")

    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = leaf(Layout.Resource(false), ResourceReferenceImpl(LaidOut))

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T =
        nested(adapter)

    // A builtin is its own optional, and so is a value that takes the null itself, laid out alone.
    @Suppress("UNCHECKED_CAST")
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = when (val form = nullableFormOf(adapter)) {
        is NullableForm.Builtin -> exportModel(property, nullableOf(form.adapter))

        is NullableForm.Itself -> {
            val inner = nested(form.adapter as ExportAdapter<Any?, *>)
            OptionalReferenceImpl.present(inner) as OptionalReference<T>
        }

        NullableForm.Presence -> exportPresent(adapter)
    }

    override fun <T> exportDefaulted(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = exportPresent(adapter)

    // The presence, then the model, whose leaves cross only when it is present, so they keep their
    // own nullability.
    private fun <T> exportPresent(adapter: ExportAdapter<T, *>): OptionalReference<T> {
        val presence = leaves.size
        leaves += Layout.Presence(0)

        val model = nested(adapter)
        leaves[presence] = Layout.Presence((leaves.size - presence - 1).toShortChecking())

        return OptionalReferenceImpl.presence(LaidOut, model)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = leaf(
        Layout.Flow(layouts.exported(adapter), nullable = false),
        FlowReferenceImpl(LaidOut) { error(LAID_OUT) }
    )

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, C> collection(
        kind: ValueType.Elements,
        adapter: ExportAdapter<T, *>,
        twin: (Operand, (ElementHandle) -> T) -> C
    ): C = leaf(Layout.Elements(kind, layouts.exported(adapter), nullable = false), twin(LaidOut) {
        error(LAID_OUT)
    })

    override fun <T> exportList(
        property: KProperty1<Export, ListReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ListReference<T> = collection(ValueType.OfList, adapter, ::ListReferenceImpl)

    override fun <T> exportSet(
        property: KProperty1<Export, SetReference<T>>,
        adapter: ExportAdapter<T, *>
    ): SetReference<T> = collection(ValueType.OfSet, adapter, ::SetReferenceImpl)

    override fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T> = collection(ValueType.OfList, adapter, ::ArrayReferenceImpl)

    override fun <K, V> exportMap(
        property: KProperty1<Export, MapReference<K, V>>,
        key: ExportAdapter<K, *>,
        value: ExportAdapter<V, *>
    ): MapReference<K, V> = leaf(
        Layout.Map(layouts.exported(key), layouts.exported(value), nullable = false),
        MapReferenceImpl(
            operand = LaidOut,
            key = { error(LAID_OUT) },
            value = { _, _ -> error(LAID_OUT) }
        )
    )

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    override fun <A, B> exportPair(
        property: KProperty1<Export, PairReference<A, B>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>
    ): PairReference<A, B> = PairReferenceImpl(nested(first), nested(second))

    override fun <A, B, C> exportTriple(
        property: KProperty1<Export, TripleReference<A, B, C>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>,
        third: ExportAdapter<C, *>
    ): TripleReference<A, B, C> = TripleReferenceImpl(nested(first), nested(second), nested(third))

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M> = leaf(
        layouts.exported(type, nullable = false),
        SealedReferenceImpl(LaidOut, nullable = false, type)
    )

    override fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?> = leaf(
        layouts.exported(type, nullable = true),
        SealedReferenceImpl(LaidOut, nullable = true, type)
    )

    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: InOutAdapter<*, P>
    ): CompositeReference<T, M> = CompositeReferenceImpl(nested(transfer), mapper)
}

// The operand of every leaf of a laid out export, which never enters a program.
private object LaidOut : Operand {

    override fun emit(block: Block<*>) = error(LAID_OUT)
}

private const val LAID_OUT = "A laid out export never enters a program"
