package remex.client.adapter

import remex.adapter.ExportAdapter
import remex.adapter.InOutAdapter
import remex.adapter.Mapper
import remex.adapter.SealedType
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.ArrayReferenceImpl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.CompositeReferenceImpl
import remex.client.compiler.reference.FlowReferenceImpl
import remex.client.compiler.reference.HandleReferenceImpl
import remex.client.compiler.reference.ListReferenceImpl
import remex.client.compiler.reference.MapReferenceImpl
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.PairReferenceImpl
import remex.client.compiler.reference.ResourceReferenceImpl
import remex.client.compiler.reference.SealedReferenceImpl
import remex.client.compiler.reference.SetReferenceImpl
import remex.client.compiler.reference.TripleReferenceImpl
import remex.client.compiler.reference.flatModelOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.modelOf
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.presenceOf
import remex.client.compiler.reference.transferOf
import remex.client.field.ExportFields
import remex.client.field.FieldGetter
import remex.client.field.NullableBoolean
import remex.client.field.orNullable
import remex.client.field.part
import remex.client.field.pulledFrom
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
import remex.utils.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

/**
 * Below a nullable model, the exporter is nullable: its leaves are absent with the model.
 */
internal class ExporterImpl<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val fields: ExportFields<Root>,
    private val parentPath: String? = null,
    private val nullable: Boolean = false
) : BuiltinExporter<Export>,
    UnsafeCloseableScope() {

    private fun add(
        path: String,
        type: ValueType<*>,
        getter: FieldGetter<Root, Reference?>
    ): Operand = fields.add(path, if (nullable) type.orNullable() else type, getter)

    // The path names the local of the field.
    private inline fun <R> export(
        property: KProperty1<Export, *>,
        block: (path: String) -> R
    ): R = notClosed {
        block(parentPath?.let { "$it.${property.name}" } ?: property.name)
    }

    override fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, P>,
        type: BuiltinType<*, P>
    ): P = export(property) { path ->
        type(add(path, type.valueType, getter.then(property)))
    }

    override fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, OptionalReference<P>>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = export(property) { path ->
        val operand = add(path, ValueType.nullable(type.valueType), getter.then(property))
        OptionalReferenceImpl.of(type, operand)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = export(property) { path ->
        HandleReferenceImpl(add(path, ValueType.OfServerHandle, getter.then(property)))
    }

    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = export(property) { path ->
        ResourceReferenceImpl(add(path, ValueType.OfResource, getter.then(property)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportModel(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T = export(property) { path ->
        ExporterImpl(
            getter = getter.then(property),
            fields = fields,
            parentPath = path,
            nullable = nullable
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    // A builtin is its own optional. A value that takes the null itself is laid out alone, its
    // leaves nullable by their own types.
    @Suppress("UNCHECKED_CAST")
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = when (val form = nullableFormOf(adapter)) {
        is NullableForm.Builtin -> exportModel(property, nullableOf(form.adapter))

        is NullableForm.Itself -> export(property) { path ->
            val inner = ExporterImpl(
                getter = getter.then<OptionalReference<T>?>(property).map { flatModelOf(it) },
                fields = fields,
                parentPath = path,
                nullable = nullable
            ).use { scope ->
                (form.adapter as ExportAdapter<Any?, *>).run { scope.describe() }
            }

            OptionalReferenceImpl.present(inner) as OptionalReference<T>
        }

        NullableForm.Presence -> exportPresent(property, adapter, given = false)
    }

    override fun <T> exportDefaulted(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = exportPresent(property, adapter, given = true)

    // The presence, true or null, then the model with every leaf nullable. A given defaulted field
    // is present even when null.
    private fun <T> exportPresent(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>,
        given: Boolean
    ): OptionalReference<T> = export(property) { path ->
        val value = getter.then<OptionalReference<T>?>(property)
        val present = value.map<Reference?> { presenceOf(it, given) }
        val presence = fields.add("$path?", NullableBoolean, present)

        @Suppress("UNCHECKED_CAST")
        val model = ExporterImpl(
            getter = value.map { modelOf(it) as T },
            fields = fields,
            parentPath = path,
            nullable = true
        ).use { scope ->
            adapter.run { scope.describe() }
        }

        OptionalReferenceImpl.presence(presence, model)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    // One leaf, the closure of the flow. An element is read from its own handle.
    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = export(property) { path ->
        val operand = add(path, ValueType.OfFlow, getter.then(property))
        FlowReferenceImpl(operand) { element -> adapter.pulledFrom(element) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    // One leaf, the handle of the collection. An element is read from its own handle.
    private fun <T, C> exportCollection(
        property: KProperty1<Export, Reference>,
        adapter: ExportAdapter<T, *>,
        valueType: ValueType.Elements,
        kind: (Operand, (ElementHandle) -> T) -> C
    ): C = export(property) { path ->
        val operand = add(path, valueType, getter.then(property))
        kind(operand) { element -> adapter.pulledFrom(element) }
    }

    override fun <T> exportList(
        property: KProperty1<Export, ListReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ListReference<T> = exportCollection(property, adapter, ValueType.OfList, ::ListReferenceImpl)

    override fun <T> exportSet(
        property: KProperty1<Export, SetReference<T>>,
        adapter: ExportAdapter<T, *>
    ): SetReference<T> = exportCollection(property, adapter, ValueType.OfSet, ::SetReferenceImpl)

    override fun <K, V> exportMap(
        property: KProperty1<Export, MapReference<K, V>>,
        key: ExportAdapter<K, *>,
        value: ExportAdapter<V, *>
    ): MapReference<K, V> = export(property) { path ->
        MapReferenceImpl(
            operand = add(path, ValueType.OfMap, getter.then(property)),
            key = { element -> key.pulledFrom(element) },
            value = { element, firstField -> value.pulledFrom(element, firstField) }
        )
    }

    override fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T> =
        exportCollection(property, adapter, ValueType.OfList, ::ArrayReferenceImpl)

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    // Each part is exported like a nested model, under the path of the field.
    private fun <T> exportPart(
        path: String,
        name: String,
        getter: FieldGetter<Root, T>,
        adapter: ExportAdapter<T, *>
    ): T = ExporterImpl(getter, fields, "$path.$name", nullable).use { scope ->
        adapter.run { scope.describe() }
    }

    override fun <A, B> exportPair(
        property: KProperty1<Export, PairReference<A, B>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>
    ): PairReference<A, B> = export(property) { path ->
        val pair = getter.then(property)

        PairReferenceImpl(
            exportPart(path, "first", pair.part { it.impl.first }, first),
            exportPart(path, "second", pair.part { it.impl.second }, second)
        )
    }

    override fun <A, B, C> exportTriple(
        property: KProperty1<Export, TripleReference<A, B, C>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>,
        third: ExportAdapter<C, *>
    ): TripleReference<A, B, C> = export(property) { path ->
        val triple = getter.then(property)

        TripleReferenceImpl(
            exportPart(path, "first", triple.part { it.impl.first }, first),
            exportPart(path, "second", triple.part { it.impl.second }, second),
            exportPart(path, "third", triple.part { it.impl.third }, third)
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // One leaf, the sealed value. A case given by its twin becomes one when the leaf is written.
    private fun <M> exportedSealed(
        property: KProperty1<Export, Reference?>,
        type: SealedType<*>,
        optional: Boolean
    ): SealedReference<M> = export(property) { path ->
        val held = optional || nullable
        val valueType = if (optional) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed

        SealedReferenceImpl(add(path, valueType, getter.then(property)), held, type)
    }

    override fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M> = exportedSealed(property, type, optional = false)

    override fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?> = exportedSealed(property, type, optional = true)

    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: InOutAdapter<*, P>
    ): CompositeReference<T, M> = export(property) { path ->
        @Suppress("UNCHECKED_CAST")
        val inner = ExporterImpl(
            getter = getter.then<CompositeReference<T, M>?>(property).map { transferOf(it) as P },
            fields = fields,
            parentPath = path,
            nullable = nullable
        ).use { scope ->
            transfer.run { scope.describe() }
        }

        CompositeReferenceImpl(inner, mapper)
    }
}
