package shuttle.adapters

import kotlinx.coroutines.flow.Flow
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.FlowPrimitive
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

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, O> FlowPrimitive<T>.value(adapter: ExportAdapter<T, O>): Flow<O>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowBooleanValue")
    public val FlowPrimitive<BooleanPrimitive>.value: Flow<Boolean>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowByteValue")
    public val FlowPrimitive<BytePrimitive>.value: Flow<Byte>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowShortValue")
    public val FlowPrimitive<ShortPrimitive>.value: Flow<Short>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowIntValue")
    public val FlowPrimitive<IntPrimitive>.value: Flow<Int>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowLongValue")
    public val FlowPrimitive<LongPrimitive>.value: Flow<Long>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowFloatValue")
    public val FlowPrimitive<FloatPrimitive>.value: Flow<Float>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowDoubleValue")
    public val FlowPrimitive<DoublePrimitive>.value: Flow<Double>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowCharValue")
    public val FlowPrimitive<CharPrimitive>.value: Flow<Char>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowStringValue")
    public val FlowPrimitive<StringPrimitive>.value: Flow<String>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowByteArrayValue")
    public val FlowPrimitive<ByteArrayPrimitive>.value: Flow<ByteArray>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("flowOptionalValue")
    public fun <T : Any, O> FlowPrimitive<T?>.value(adapter: ExportAdapter<T, O>): Flow<O?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalBooleanValue")
    public val FlowPrimitive<OptionalPrimitive<BooleanPrimitive>>.value: Flow<Boolean?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalByteValue")
    public val FlowPrimitive<OptionalPrimitive<BytePrimitive>>.value: Flow<Byte?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalShortValue")
    public val FlowPrimitive<OptionalPrimitive<ShortPrimitive>>.value: Flow<Short?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalIntValue")
    public val FlowPrimitive<OptionalPrimitive<IntPrimitive>>.value: Flow<Int?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalLongValue")
    public val FlowPrimitive<OptionalPrimitive<LongPrimitive>>.value: Flow<Long?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalFloatValue")
    public val FlowPrimitive<OptionalPrimitive<FloatPrimitive>>.value: Flow<Float?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalDoubleValue")
    public val FlowPrimitive<OptionalPrimitive<DoublePrimitive>>.value: Flow<Double?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalCharValue")
    public val FlowPrimitive<OptionalPrimitive<CharPrimitive>>.value: Flow<Char?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalStringValue")
    public val FlowPrimitive<OptionalPrimitive<StringPrimitive>>.value: Flow<String?>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("flowOptionalByteArrayValue")
    public val FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>>.value: Flow<ByteArray?>
}
