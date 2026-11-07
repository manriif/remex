package shuttle.client.adapter

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.CompositeReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.adapter.Mapper
import shuttle.resource.ResourceHandle

public interface ReferenceImporter<Input> : Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I

    public override fun importBoolean(property: KProperty1<Input, Boolean>): BooleanReference

    public override fun importByte(property: KProperty1<Input, Byte>): ByteReference

    public override fun importShort(property: KProperty1<Input, Short>): ShortReference

    public override fun importInt(property: KProperty1<Input, Int>): IntReference

    public override fun importLong(property: KProperty1<Input, Long>): LongReference

    public override fun importFloat(property: KProperty1<Input, Float>): FloatReference

    public override fun importDouble(property: KProperty1<Input, Double>): DoubleReference

    public override fun importChar(property: KProperty1<Input, Char>): CharReference

    public override fun importString(property: KProperty1<Input, String>): StringReference

    public override fun importByteArray(property: KProperty1<Input, ByteArray>): ByteArrayReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public override fun importOptionalBoolean(
        property: KProperty1<Input, Boolean?>
    ): OptionalReference<BooleanReference>

    public override fun importOptionalByte(
        property: KProperty1<Input, Byte?>
    ): OptionalReference<ByteReference>

    public override fun importOptionalShort(
        property: KProperty1<Input, Short?>
    ): OptionalReference<ShortReference>

    public override fun importOptionalInt(
        property: KProperty1<Input, Int?>
    ): OptionalReference<IntReference>

    public override fun importOptionalLong(
        property: KProperty1<Input, Long?>
    ): OptionalReference<LongReference>

    public override fun importOptionalFloat(
        property: KProperty1<Input, Float?>
    ): OptionalReference<FloatReference>

    public override fun importOptionalDouble(
        property: KProperty1<Input, Double?>
    ): OptionalReference<DoubleReference>

    public override fun importOptionalChar(
        property: KProperty1<Input, Char?>
    ): OptionalReference<CharReference>

    public override fun importOptionalString(
        property: KProperty1<Input, String?>
    ): OptionalReference<StringReference>

    public override fun importOptionalByteArray(
        property: KProperty1<Input, ByteArray?>
    ): OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, I> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    // Only program inputs hold collections. They travel as flows.
    public fun <T, I> importIterable(
        property: KProperty1<Input, Iterable<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowReference<I>

    public fun <T, I> importIterable(
        property: KProperty1<Input, Iterable<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    public fun <T, I> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowReference<I>

    public fun <T, I> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    public override fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E>

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public override fun <T> importResource(
        property: KProperty1<Input, ResourceHandle<T>>
    ): ResourceReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    public override fun <T, M : Mapper<T, X>, X, P> importComposite(
        property: KProperty1<Input, T>,
        mapper: M,
        transfer: TransferAdapter<X, P>
    ): CompositeReference<T, M>

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    public override fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I>

    public fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ReferenceImportAdapter<T, I>
    ): OptionalReference<I>

    public override fun <T, I> importDefaulted(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I>
}
