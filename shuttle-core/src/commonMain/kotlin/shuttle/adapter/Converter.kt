package shuttle.adapter

import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import kotlin.jvm.JvmName

public interface Converter {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, O> T.value(adapter: ExportAdapter<T, O>): O

    public val BooleanPrimitive.value: Boolean

    public val BytePrimitive.value: Byte

    public val ShortPrimitive.value: Short

    public val IntPrimitive.value: Int

    public val LongPrimitive.value: Long

    public val FloatPrimitive.value: Float

    public val DoublePrimitive.value: Double

    public val CharPrimitive.value: Char

    public val StringPrimitive.value: String

    public val ByteArrayPrimitive.value: ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalBooleanValue")
    public val OptionalPrimitive<BooleanPrimitive>.value: Boolean?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalByteValue")
    public val OptionalPrimitive<BytePrimitive>.value: Byte?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalShortValue")
    public val OptionalPrimitive<ShortPrimitive>.value: Short?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalIntValue")
    public val OptionalPrimitive<IntPrimitive>.value: Int?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalLongValue")
    public val OptionalPrimitive<LongPrimitive>.value: Long?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalFloatValue")
    public val OptionalPrimitive<FloatPrimitive>.value: Float?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalDoubleValue")
    public val OptionalPrimitive<DoublePrimitive>.value: Double?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalCharValue")
    public val OptionalPrimitive<CharPrimitive>.value: Char?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalStringValue")
    public val OptionalPrimitive<StringPrimitive>.value: String?

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("optionalByteArrayValue")
    public val OptionalPrimitive<ByteArrayPrimitive>.value: ByteArray?
}
