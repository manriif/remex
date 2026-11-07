package shuttle.adapter

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.FlowCollectorPrimitive
import shuttle.primitive.FlowPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.resource.ResourceHandle

@ShuttleGeneratedApi
public interface Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I

    // A presence leaf, then the leaves of the model, each nullable.
    public fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ImportAdapter<T, I>
    ): OptionalPrimitive<I>

    // A defaulted nullable field, given even when null: a true presence, then its value.
    public fun <T, I> importDefaulted(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): OptionalPrimitive<I>

    public fun importBoolean(property: KProperty1<Input, Boolean>): BooleanPrimitive

    public fun importByte(property: KProperty1<Input, Byte>): BytePrimitive

    public fun importShort(property: KProperty1<Input, Short>): ShortPrimitive

    public fun importInt(property: KProperty1<Input, Int>): IntPrimitive

    public fun importLong(property: KProperty1<Input, Long>): LongPrimitive

    public fun importFloat(property: KProperty1<Input, Float>): FloatPrimitive

    public fun importDouble(property: KProperty1<Input, Double>): DoublePrimitive

    public fun importChar(property: KProperty1<Input, Char>): CharPrimitive

    public fun importString(property: KProperty1<Input, String>): StringPrimitive

    public fun importByteArray(property: KProperty1<Input, ByteArray>): ByteArrayPrimitive

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun importOptionalBoolean(
        property: KProperty1<Input, Boolean?>
    ): OptionalPrimitive<BooleanPrimitive>

    public fun importOptionalByte(
        property: KProperty1<Input, Byte?>
    ): OptionalPrimitive<BytePrimitive>

    public fun importOptionalShort(
        property: KProperty1<Input, Short?>
    ): OptionalPrimitive<ShortPrimitive>

    public fun importOptionalInt(property: KProperty1<Input, Int?>): OptionalPrimitive<IntPrimitive>

    public fun importOptionalLong(
        property: KProperty1<Input, Long?>
    ): OptionalPrimitive<LongPrimitive>

    public fun importOptionalFloat(
        property: KProperty1<Input, Float?>
    ): OptionalPrimitive<FloatPrimitive>

    public fun importOptionalDouble(
        property: KProperty1<Input, Double?>
    ): OptionalPrimitive<DoublePrimitive>

    public fun importOptionalChar(
        property: KProperty1<Input, Char?>
    ): OptionalPrimitive<CharPrimitive>

    public fun importOptionalString(
        property: KProperty1<Input, String?>
    ): OptionalPrimitive<StringPrimitive>

    public fun importOptionalByteArray(
        property: KProperty1<Input, ByteArray?>
    ): OptionalPrimitive<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, I> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowPrimitive<I>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorPrimitive<E>

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> importResource(
        property: KProperty1<Input, ResourceHandle<T>>
    ): ResourcePrimitive<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The value is mapped, then imported like its transfer.
    public fun <T, M : Mapper<T, X>, X, P> importComposite(
        property: KProperty1<Input, T>,
        mapper: M,
        transfer: TransferAdapter<X, P>
    ): CompositePrimitive<T, M>
}
