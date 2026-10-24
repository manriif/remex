package shuttle.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.FlowCollectorPrimitive
import shuttle.primitive.FlowPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

public interface Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T: Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I

    public fun import(property: KProperty1<Input, Boolean>): BooleanPrimitive

    public fun import(property: KProperty1<Input, Byte>): BytePrimitive

    public fun import(property: KProperty1<Input, Short>): ShortPrimitive

    public fun import(property: KProperty1<Input, Int>): IntPrimitive

    public fun import(property: KProperty1<Input, Long>): LongPrimitive

    public fun import(property: KProperty1<Input, Float>): FloatPrimitive

    public fun import(property: KProperty1<Input, Double>): DoublePrimitive

    public fun import(property: KProperty1<Input, Char>): CharPrimitive

    public fun import(property: KProperty1<Input, String>): StringPrimitive

    public fun import(property: KProperty1<Input, ByteArray>): ByteArrayPrimitive

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalBoolean")
    public fun import(property: KProperty1<Input, Boolean?>): OptionalPrimitive<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByte")
    public fun import(property: KProperty1<Input, Byte?>): OptionalPrimitive<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalShort")
    public fun import(property: KProperty1<Input, Short?>): OptionalPrimitive<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalInt")
    public fun import(property: KProperty1<Input, Int?>): OptionalPrimitive<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalLong")
    public fun import(property: KProperty1<Input, Long?>): OptionalPrimitive<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalFloat")
    public fun import(property: KProperty1<Input, Float?>): OptionalPrimitive<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalDouble")
    public fun import(property: KProperty1<Input, Double?>): OptionalPrimitive<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalChar")
    public fun import(property: KProperty1<Input, Char?>): OptionalPrimitive<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalString")
    public fun import(property: KProperty1<Input, String?>): OptionalPrimitive<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByteArray")
    public fun import(
        property: KProperty1<Input, ByteArray?>
    ): OptionalPrimitive<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    public fun <T, I> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowPrimitive<I>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollector")
    public fun <T, E> import(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorPrimitive<E>
}
