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
    public fun import(property: KProperty1<Input, ByteArray?>): OptionalPrimitive<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    public fun <T: Any, I> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowPrimitive<I>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowBoolean")
    public fun import(property: KProperty1<Input, Flow<Boolean>>): FlowPrimitive<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByte")
    public fun import(property: KProperty1<Input, Flow<Byte>>): FlowPrimitive<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowShort")
    public fun import(property: KProperty1<Input, Flow<Short>>): FlowPrimitive<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowInt")
    public fun import(property: KProperty1<Input, Flow<Int>>): FlowPrimitive<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowLong")
    public fun import(property: KProperty1<Input, Flow<Long>>): FlowPrimitive<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowFloat")
    public fun import(property: KProperty1<Input, Flow<Float>>): FlowPrimitive<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowDouble")
    public fun import(property: KProperty1<Input, Flow<Double>>): FlowPrimitive<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowChar")
    public fun import(property: KProperty1<Input, Flow<Char>>): FlowPrimitive<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowString")
    public fun import(property: KProperty1<Input, Flow<String>>): FlowPrimitive<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByteArray")
    public fun import(property: KProperty1<Input, Flow<ByteArray>>): FlowPrimitive<ByteArrayPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalBoolean")
    public fun import(
        property: KProperty1<Input, Flow<Boolean?>>
    ): FlowPrimitive<OptionalPrimitive<BooleanPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByte")
    public fun import(
        property: KProperty1<Input, Flow<Byte?>>
    ): FlowPrimitive<OptionalPrimitive<BytePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalShort")
    public fun import(
        property: KProperty1<Input, Flow<Short?>>
    ): FlowPrimitive<OptionalPrimitive<ShortPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalInt")
    public fun import(
        property: KProperty1<Input, Flow<Int?>>
    ): FlowPrimitive<OptionalPrimitive<IntPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalLong")
    public fun import(
        property: KProperty1<Input, Flow<Long?>>
    ): FlowPrimitive<OptionalPrimitive<LongPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalFloat")
    public fun import(
        property: KProperty1<Input, Flow<Float?>>
    ): FlowPrimitive<OptionalPrimitive<FloatPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalDouble")
    public fun import(
        property: KProperty1<Input, Flow<Double?>>
    ): FlowPrimitive<OptionalPrimitive<DoublePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalChar")
    public fun import(
        property: KProperty1<Input, Flow<Char?>>
    ): FlowPrimitive<OptionalPrimitive<CharPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalString")
    public fun import(
        property: KProperty1<Input, Flow<String?>>
    ): FlowPrimitive<OptionalPrimitive<StringPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByteArray")
    public fun import(
        property: KProperty1<Input, Flow<ByteArray?>>
    ): FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>>
}