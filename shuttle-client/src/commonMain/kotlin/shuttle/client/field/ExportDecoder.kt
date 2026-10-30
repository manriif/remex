package shuttle.client.field

import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.codec.Decoder
import shuttle.codec.decode
import shuttle.message.decodeLeaf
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

private fun <Export, Output> ExportAdapter<Export, Output>.decodeOutput(
    leaf: (ValueType<*>) -> Any?
): Output {
    val fields = ExportFields<Export> { _, valueType, _ ->
        DecodedOperand(leaf(valueType))
    }

    val export = ExporterImpl(FieldGetter.self(), fields)
        .use { it.describe() }

    return with(DecodedConverter) { convert(export) }
}

// Decodes the leaves of an export in the adapter order, then converts the export.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(scope: Decoder.Scope): Output =
    decodeOutput { it.decode(scope) }

// Same, for leaves that carry their type: fault data and collected elements.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeLeaves(
    scope: Decoder.Scope
): Output = decodeOutput { scope.decodeLeaf()?.value }

///////////////////////////////////////////////////////////////////////////
// Decoded values
///////////////////////////////////////////////////////////////////////////

// Holds a decoded leaf in place of the instructions that would read it.
private class DecodedOperand(val value: Any?) : Operand {

    override fun emit(block: Block<*>) = error("A decoded value has no instructions")
}

private object DecodedConverter : Converter {

    @Suppress("UNCHECKED_CAST")
    private fun <T> Primitive.decoded(): T =
        ((this as Reference).referenceImpl.operand as DecodedOperand).value as T

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O =
        adapter.run { convert(this@modelValue) }

    override val BooleanPrimitive.booleanValue: Boolean
        get() = decoded()

    override val BytePrimitive.byteValue: Byte
        get() = decoded()

    override val ShortPrimitive.shortValue: Short
        get() = decoded()

    override val IntPrimitive.intValue: Int
        get() = decoded()

    override val LongPrimitive.longValue: Long
        get() = decoded()

    override val FloatPrimitive.floatValue: Float
        get() = decoded()

    override val DoublePrimitive.doubleValue: Double
        get() = decoded()

    override val CharPrimitive.charValue: Char
        get() = decoded()

    override val StringPrimitive.stringValue: String
        get() = decoded()

    override val ByteArrayPrimitive.byteArrayValue: ByteArray
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override val OptionalPrimitive<BooleanPrimitive>.optionalBooleanValue: Boolean?
        get() = decoded()

    override val OptionalPrimitive<BytePrimitive>.optionalByteValue: Byte?
        get() = decoded()

    override val OptionalPrimitive<ShortPrimitive>.optionalShortValue: Short?
        get() = decoded()

    override val OptionalPrimitive<IntPrimitive>.optionalIntValue: Int?
        get() = decoded()

    override val OptionalPrimitive<LongPrimitive>.optionalLongValue: Long?
        get() = decoded()

    override val OptionalPrimitive<FloatPrimitive>.optionalFloatValue: Float?
        get() = decoded()

    override val OptionalPrimitive<DoublePrimitive>.optionalDoubleValue: Double?
        get() = decoded()

    override val OptionalPrimitive<CharPrimitive>.optionalCharValue: Char?
        get() = decoded()

    override val OptionalPrimitive<StringPrimitive>.optionalStringValue: String?
        get() = decoded()

    override val OptionalPrimitive<ByteArrayPrimitive>.optionalByteArrayValue: ByteArray?
        get() = decoded()
}
