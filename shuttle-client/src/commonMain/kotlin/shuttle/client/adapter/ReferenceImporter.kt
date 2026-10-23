package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Importer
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
    public fun <T, I> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollector")
    public override fun <T, E> import(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E>
}
