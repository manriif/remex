package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapters.ExportAdapter
import shuttle.adapters.Importer
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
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
import kotlin.reflect.KProperty1

public interface ReferenceImporter<Input> : Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I

    public override fun import(property: KProperty1<Input, Boolean>): BooleanReference

    public override fun import(property: KProperty1<Input, Byte>): ByteReference

    public override fun import(property: KProperty1<Input, Short>): ShortReference

    public override fun import(property: KProperty1<Input, Int>): IntReference

    public override fun import(property: KProperty1<Input, Long>): LongReference

    public override fun import(property: KProperty1<Input, Float>): FloatReference

    public override fun import(property: KProperty1<Input, Double>): DoubleReference

    public override fun import(property: KProperty1<Input, Char>): CharReference

    public override fun import(property: KProperty1<Input, String>): StringReference

    public override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalBoolean")
    public override fun import(
        property: KProperty1<Input, Boolean?>
    ): OptionalReference<BooleanReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByte")
    public override fun import(
        property: KProperty1<Input, Byte?>
    ): OptionalReference<ByteReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalShort")
    public override fun import(
        property: KProperty1<Input, Short?>
    ): OptionalReference<ShortReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalInt")
    public override fun import(
        property: KProperty1<Input, Int?>
    ): OptionalReference<IntReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalLong")
    public override fun import(
        property: KProperty1<Input, Long?>
    ): OptionalReference<LongReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalFloat")
    public override fun import(
        property: KProperty1<Input, Float?>
    ): OptionalReference<FloatReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalDouble")
    public override fun import(
        property: KProperty1<Input, Double?>
    ): OptionalReference<DoubleReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalChar")
    public override fun import(
        property: KProperty1<Input, Char?>
    ): OptionalReference<CharReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalString")
    public override fun import(
        property: KProperty1<Input, String?>
    ): OptionalReference<StringReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByteArray")
    public override fun import(
        property: KProperty1<Input, ByteArray?>
    ): OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    public fun <T : Any, I> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowBoolean")
    public override fun import(
        property: KProperty1<Input, Flow<Boolean>>
    ): FlowReference<BooleanReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByte")
    public override fun import(
        property: KProperty1<Input, Flow<Byte>>
    ): FlowReference<ByteReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowShort")
    public override fun import(
        property: KProperty1<Input, Flow<Short>>
    ): FlowReference<ShortReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowInt")
    public override fun import(
        property: KProperty1<Input, Flow<Int>>
    ): FlowReference<IntReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowLong")
    public override fun import(
        property: KProperty1<Input, Flow<Long>>
    ): FlowReference<LongReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowFloat")
    public override fun import(
        property: KProperty1<Input, Flow<Float>>
    ): FlowReference<FloatReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowDouble")
    public override fun import(
        property: KProperty1<Input, Flow<Double>>
    ): FlowReference<DoubleReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowChar")
    public override fun import(
        property: KProperty1<Input, Flow<Char>>
    ): FlowReference<CharReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowString")
    public override fun import(
        property: KProperty1<Input, Flow<String>>
    ): FlowReference<StringReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByteArray")
    public override fun import(
        property: KProperty1<Input, Flow<ByteArray>>
    ): FlowReference<ByteArrayReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalBoolean")
    public override fun import(
        property: KProperty1<Input, Flow<Boolean?>>
    ): FlowReference<OptionalReference<BooleanReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByte")
    public override fun import(
        property: KProperty1<Input, Flow<Byte?>>
    ): FlowReference<OptionalReference<ByteReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalShort")
    public override fun import(
        property: KProperty1<Input, Flow<Short?>>
    ): FlowReference<OptionalReference<ShortReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalInt")
    public override fun import(
        property: KProperty1<Input, Flow<Int?>>
    ): FlowReference<OptionalReference<IntReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalLong")
    public override fun import(
        property: KProperty1<Input, Flow<Long?>>
    ): FlowReference<OptionalReference<LongReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalFloat")
    public override fun import(
        property: KProperty1<Input, Flow<Float?>>
    ): FlowReference<OptionalReference<FloatReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalDouble")
    public override fun import(
        property: KProperty1<Input, Flow<Double?>>
    ): FlowReference<OptionalReference<DoubleReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalChar")
    public override fun import(
        property: KProperty1<Input, Flow<Char?>>
    ): FlowReference<OptionalReference<CharReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalString")
    public override fun import(
        property: KProperty1<Input, Flow<String?>>
    ): FlowReference<OptionalReference<StringReference>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByteArray")
    public override fun import(
        property: KProperty1<Input, Flow<ByteArray?>>
    ): FlowReference<OptionalReference<ByteArrayReference>>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollector")
    public override fun <T, E> import(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorBoolean")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Boolean>>
    ): FlowCollectorReference<BooleanPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorByte")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Byte>>
    ): FlowCollectorReference<BytePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorShort")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Short>>
    ): FlowCollectorReference<ShortPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorInt")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Int>>
    ): FlowCollectorReference<IntPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorLong")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Long>>
    ): FlowCollectorReference<LongPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorFloat")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Float>>
    ): FlowCollectorReference<FloatPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorDouble")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Double>>
    ): FlowCollectorReference<DoublePrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorChar")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Char>>
    ): FlowCollectorReference<CharPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorString")
    public override fun import(
        property: KProperty1<Input, FlowCollector<String>>
    ): FlowCollectorReference<StringPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorByteArray")
    public override fun import(
        property: KProperty1<Input, FlowCollector<ByteArray>>
    ): FlowCollectorReference<ByteArrayPrimitive>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalBoolean")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Boolean?>>
    ): FlowCollectorReference<OptionalPrimitive<BooleanPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalByte")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Byte?>>
    ): FlowCollectorReference<OptionalPrimitive<BytePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalShort")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Short?>>
    ): FlowCollectorReference<OptionalPrimitive<ShortPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalInt")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Int?>>
    ): FlowCollectorReference<OptionalPrimitive<IntPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalLong")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Long?>>
    ): FlowCollectorReference<OptionalPrimitive<LongPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalFloat")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Float?>>
    ): FlowCollectorReference<OptionalPrimitive<FloatPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalDouble")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Double?>>
    ): FlowCollectorReference<OptionalPrimitive<DoublePrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalChar")
    public override fun import(
        property: KProperty1<Input, FlowCollector<Char?>>
    ): FlowCollectorReference<OptionalPrimitive<CharPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalString")
    public override fun import(
        property: KProperty1<Input, FlowCollector<String?>>
    ): FlowCollectorReference<OptionalPrimitive<StringPrimitive>>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollectorOptionalByteArray")
    public override fun import(
        property: KProperty1<Input, FlowCollector<ByteArray?>>
    ): FlowCollectorReference<OptionalPrimitive<ByteArrayPrimitive>>
}
