package shuttle.adapter

import shuttle.annotation.ShuttleGeneratedApi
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
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.resource.ResourceHandle

@ShuttleGeneratedApi
public interface Converter {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O

    public fun <T, O> OptionalModelPrimitive<T>.optionalModelValue(adapter: ExportAdapter<T, O>): O?

    public val BooleanPrimitive.booleanValue: Boolean

    public val BytePrimitive.byteValue: Byte

    public val ShortPrimitive.shortValue: Short

    public val IntPrimitive.intValue: Int

    public val LongPrimitive.longValue: Long

    public val FloatPrimitive.floatValue: Float

    public val DoublePrimitive.doubleValue: Double

    public val CharPrimitive.charValue: Char

    public val StringPrimitive.stringValue: String

    public val ByteArrayPrimitive.byteArrayValue: ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public val OptionalPrimitive<BooleanPrimitive>.optionalBooleanValue: Boolean?

    public val OptionalPrimitive<BytePrimitive>.optionalByteValue: Byte?

    public val OptionalPrimitive<ShortPrimitive>.optionalShortValue: Short?

    public val OptionalPrimitive<IntPrimitive>.optionalIntValue: Int?

    public val OptionalPrimitive<LongPrimitive>.optionalLongValue: Long?

    public val OptionalPrimitive<FloatPrimitive>.optionalFloatValue: Float?

    public val OptionalPrimitive<DoublePrimitive>.optionalDoubleValue: Double?

    public val OptionalPrimitive<CharPrimitive>.optionalCharValue: Char?

    public val OptionalPrimitive<StringPrimitive>.optionalStringValue: String?

    public val OptionalPrimitive<ByteArrayPrimitive>.optionalByteArrayValue: ByteArray?

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public val <T> ResourcePrimitive<T>.resourceValue: ResourceHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The transfer is converted, then unmapped.
    public fun <T, M : Mapper<T, X>, X, P> CompositePrimitive<T, M>.compositeValue(
        mapper: M,
        transfer: TransferAdapter<X, P>
    ): T
}
