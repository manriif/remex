package shuttle.client.adapter

import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.client.compiler.reference.namesOf
import shuttle.reference.SealedReference
import shuttle.adapter.SealedType
import shuttle.reference.HandleReference
import shuttle.client.compiler.reference.HandleReferenceImpl
import shuttle.client.field.part
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.TripleReferenceImpl
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.reference.TripleReference
import shuttle.reference.PairReference
import kotlin.reflect.KProperty1
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.ArrayReferenceImpl
import shuttle.client.compiler.reference.ListReferenceImpl
import shuttle.client.compiler.reference.SetReferenceImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.field.pulledFrom
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.client.compiler.reference.MapReferenceImpl
import shuttle.reference.SetReference
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.client.field.NullableBoolean
import shuttle.client.field.orNullable
import shuttle.adapter.Mapper
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import shuttle.reference.BuiltinReference

// Below a nullable model, the exporter is nullable: its leaves are absent with the model.
internal class ExporterImpl<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val fields: ExportFields<Root>,
    private val parentPath: String? = null,
    private val nullable: Boolean = false
) : Exporter<Export>,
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

    ///////////////////////////////////////////////////////////////////////////
    // Regular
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

    // One leaf, the closure of the flow. An element is read from its own handle.
    override fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T> = export(property) { path ->
        val operand = add(path, ValueType.OfFlow, getter.then(property))
        FlowReferenceImpl(operand) { element -> adapter.pulledFrom(element) }
    }

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Reference>,
        type: BuiltinType<*, P>
    ): P = export(property) { path ->
        type(add(path, type.valueType, getter.then(property)))
    }

    override fun exportBoolean(property: KProperty1<Export, BooleanReference>): BooleanReference =
        exportRegular(property, BuiltinType.Boolean)

    override fun exportByte(property: KProperty1<Export, ByteReference>): ByteReference =
        exportRegular(property, BuiltinType.Byte)

    override fun exportShort(property: KProperty1<Export, ShortReference>): ShortReference =
        exportRegular(property, BuiltinType.Short)

    override fun exportInt(property: KProperty1<Export, IntReference>): IntReference =
        exportRegular(property, BuiltinType.Int)

    override fun exportLong(property: KProperty1<Export, LongReference>): LongReference =
        exportRegular(property, BuiltinType.Long)

    override fun exportFloat(property: KProperty1<Export, FloatReference>): FloatReference =
        exportRegular(property, BuiltinType.Float)

    override fun exportDouble(property: KProperty1<Export, DoubleReference>): DoubleReference =
        exportRegular(property, BuiltinType.Double)

    override fun exportChar(property: KProperty1<Export, CharReference>): CharReference =
        exportRegular(property, BuiltinType.Char)

    override fun exportString(property: KProperty1<Export, StringReference>): StringReference =
        exportRegular(property, BuiltinType.String)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayReference>
    ): ByteArrayReference =
        exportRegular(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, Reference>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = export(property) { path ->
        val operand = add(path, ValueType.nullable(type.valueType), getter.then(property))
        OptionalReferenceImpl.of(type, operand)
    }

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference> = exportOptional(property, BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference> = exportOptional(property, BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference> = exportOptional(property, BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference> = exportOptional(property, BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference> = exportOptional(property, BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference> = exportOptional(property, BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference> = exportOptional(property, BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference> = exportOptional(property, BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference> = exportOptional(property, BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference> = exportOptional(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T> = export(property) { path ->
        ResourceReferenceImpl<T>(add(path, ValueType.OfResource, getter.then(property)))
    }

    override fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T> = export(property) { path ->
        HandleReferenceImpl<T>(add(path, ValueType.OfServerHandle, getter.then(property)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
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

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: TransferAdapter<*, P>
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

        CompositeReferenceImpl<T, M>(inner, namesOf(mapper))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, true or null, then the model with every leaf nullable.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T> = export(property) { path ->
        val value = getter.then<OptionalReference<T>?>(property)
        val presence = fields.add("$path?", NullableBoolean, value.map(::presenceOf))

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
    // List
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

    override fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T> =
        exportCollection(property, adapter, ValueType.OfList, ::ArrayReferenceImpl)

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
}
