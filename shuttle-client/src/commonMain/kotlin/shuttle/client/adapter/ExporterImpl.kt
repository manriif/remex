package shuttle.client.adapter

import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExporterImpl<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val fields: ExportFields<Root>,
    private val parentPath: String? = null
) : Exporter<Export>,
    UnsafeCloseableScope() {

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
            parentPath = path
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): P = export(property) { path ->
        type(fields.add(path, type.valueType, getter.then(property)))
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
        val operand = fields.add(path, ValueType.nullable(type.valueType), getter.then(property))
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
}