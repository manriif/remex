package shuttle.adapter

import kotlin.reflect.KProperty1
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

@ShuttleGeneratedApi
public interface Exporter<Export> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> exportModel(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T

    public fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalModelPrimitive<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalModelPrimitive<T>

    public fun exportBoolean(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive

    public fun exportByte(property: KProperty1<Export, BytePrimitive>): BytePrimitive

    public fun exportShort(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive

    public fun exportInt(property: KProperty1<Export, IntPrimitive>): IntPrimitive

    public fun exportLong(property: KProperty1<Export, LongPrimitive>): LongPrimitive

    public fun exportFloat(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive

    public fun exportDouble(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive

    public fun exportChar(property: KProperty1<Export, CharPrimitive>): CharPrimitive

    public fun exportString(property: KProperty1<Export, StringPrimitive>): StringPrimitive

    public fun exportByteArray(property: KProperty1<Export, ByteArrayPrimitive>): ByteArrayPrimitive

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive>

    public fun exportOptionalByte(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive>

    public fun exportOptionalShort(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive>

    public fun exportOptionalInt(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive>

    public fun exportOptionalLong(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive>

    public fun exportOptionalFloat(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive>

    public fun exportOptionalDouble(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive>

    public fun exportOptionalChar(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive>

    public fun exportOptionalString(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive>

    public fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> exportResource(
        property: KProperty1<Export, ResourcePrimitive<T>>
    ): ResourcePrimitive<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, M : Mapper<T, *>, P> exportComposite(
        property: KProperty1<Export, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    ): CompositePrimitive<T, M>
}
