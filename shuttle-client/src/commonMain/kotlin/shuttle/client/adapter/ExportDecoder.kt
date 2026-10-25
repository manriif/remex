package shuttle.client.adapter

import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.FieldGetter
import shuttle.codec.Decoder
import shuttle.codec.decode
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
import kotlin.jvm.JvmName

// Decodes the leaves of an export in the adapter order, then converts the export.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(scope: Decoder.Scope): Output {
    val fields = ExportFields<Export> { _, valueType, _ ->
        DecodedOperand(valueType.decode(scope))
    }

    val export = ExporterImpl(FieldGetter.self(), fields).use { exporter ->
        exporter.describe()
    }

    return with(DecodedConverter) { convert(export) }
}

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

    override fun <T, O> T.value(adapter: ExportAdapter<T, O>): O =
        adapter.run { convert(this@value) }

    override val BooleanPrimitive.value: Boolean
        get() = decoded()

    override val BytePrimitive.value: Byte
        get() = decoded()

    override val ShortPrimitive.value: Short
        get() = decoded()

    override val IntPrimitive.value: Int
        get() = decoded()

    override val LongPrimitive.value: Long
        get() = decoded()

    override val FloatPrimitive.value: Float
        get() = decoded()

    override val DoublePrimitive.value: Double
        get() = decoded()

    override val CharPrimitive.value: Char
        get() = decoded()

    override val StringPrimitive.value: String
        get() = decoded()

    override val ByteArrayPrimitive.value: ByteArray
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalBooleanValue")
    override val OptionalPrimitive<BooleanPrimitive>.value: Boolean?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalByteValue")
    override val OptionalPrimitive<BytePrimitive>.value: Byte?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalShortValue")
    override val OptionalPrimitive<ShortPrimitive>.value: Short?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalIntValue")
    override val OptionalPrimitive<IntPrimitive>.value: Int?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalLongValue")
    override val OptionalPrimitive<LongPrimitive>.value: Long?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalFloatValue")
    override val OptionalPrimitive<FloatPrimitive>.value: Float?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalDoubleValue")
    override val OptionalPrimitive<DoublePrimitive>.value: Double?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalCharValue")
    override val OptionalPrimitive<CharPrimitive>.value: Char?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalStringValue")
    override val OptionalPrimitive<StringPrimitive>.value: String?
        get() = decoded()

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalByteArrayValue")
    override val OptionalPrimitive<ByteArrayPrimitive>.value: ByteArray?
        get() = decoded()
}
