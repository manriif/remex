package shuttle.client.adapter

import kotlin.reflect.KProperty1
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.OptionalModelReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.client.field.NullableBoolean
import shuttle.client.field.orNullable
import shuttle.adapter.Mapper
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalModelPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType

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
        getter: FieldGetter<Root, Primitive?>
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

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): P = export(property) { path ->
        type(add(path, type.valueType, getter.then(property)))
    }

    override fun exportBoolean(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        exportRegular(property, BuiltinType.Boolean)

    override fun exportByte(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        exportRegular(property, BuiltinType.Byte)

    override fun exportShort(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        exportRegular(property, BuiltinType.Short)

    override fun exportInt(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        exportRegular(property, BuiltinType.Int)

    override fun exportLong(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        exportRegular(property, BuiltinType.Long)

    override fun exportFloat(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        exportRegular(property, BuiltinType.Float)

    override fun exportDouble(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        exportRegular(property, BuiltinType.Double)

    override fun exportChar(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        exportRegular(property, BuiltinType.Char)

    override fun exportString(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        exportRegular(property, BuiltinType.String)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayPrimitive>
    ): ByteArrayPrimitive =
        exportRegular(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = export(property) { path ->
        val operand = add(path, ValueType.nullable(type.valueType), getter.then(property))
        OptionalReferenceImpl(type, operand)
    }

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = exportOptional(property, BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = exportOptional(property, BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = exportOptional(property, BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = exportOptional(property, BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = exportOptional(property, BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = exportOptional(property, BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = exportOptional(property, BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = exportOptional(property, BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = exportOptional(property, BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = exportOptional(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportResource(
        property: KProperty1<Export, ResourcePrimitive<T>>
    ): ResourcePrimitive<T> = export(property) { path ->
        ResourceReferenceImpl<T>(add(path, ValueType.OfResource, getter.then(property)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, M : Mapper<T, *>, P> exportComposite(
        property: KProperty1<Export, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    ): CompositePrimitive<T, M> = export(property) { path ->
        @Suppress("UNCHECKED_CAST")
        val inner = ExporterImpl(
            getter = getter.then(property).map { transferOf(it) as P },
            fields = fields,
            parentPath = path,
            nullable = nullable
        ).use { scope ->
            transfer.run { scope.describe() }
        }

        CompositeReferenceImpl<T, M>(inner, transfer)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, true or null, then the model with every leaf nullable.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalModelPrimitive<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalModelPrimitive<T> = export(property) { path ->
        val value = getter.then(property)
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

        OptionalModelReferenceImpl(OptionalReferenceImpl(BuiltinType.Boolean, presence), model)
    }
}
