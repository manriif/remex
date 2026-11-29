package remex.adapter

import remex.reference.HandleReference
import remex.handle.ServerHandle
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.ClientCallbackReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.ArrayReference
import remex.reference.SetReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.TripleReference
import remex.reference.ResourceReference
import remex.reference.SealedReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.handle.ResourceHandle

/**
 * Imports the properties of an input model as the fields of its twin, for [ImportAdapter.create].
 * Each kind of property has its own function, which takes the property and returns the reference
 * that the twin holds.
 *
 * @param Input the type of the model
 */
@RemexGeneratedApi
public interface Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    public fun importBoolean(property: KProperty1<Input, Boolean>): BooleanReference

    public fun importByte(property: KProperty1<Input, Byte>): ByteReference

    public fun importShort(property: KProperty1<Input, Short>): ShortReference

    public fun importInt(property: KProperty1<Input, Int>): IntReference

    public fun importLong(property: KProperty1<Input, Long>): LongReference

    public fun importFloat(property: KProperty1<Input, Float>): FloatReference

    public fun importDouble(property: KProperty1<Input, Double>): DoubleReference

    public fun importChar(property: KProperty1<Input, Char>): CharReference

    public fun importString(property: KProperty1<Input, String>): StringReference

    public fun importByteArray(property: KProperty1<Input, ByteArray>): ByteArrayReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun importOptionalBoolean(
        property: KProperty1<Input, Boolean?>
    ): OptionalReference<BooleanReference>

    public fun importOptionalByte(
        property: KProperty1<Input, Byte?>
    ): OptionalReference<ByteReference>

    public fun importOptionalShort(
        property: KProperty1<Input, Short?>
    ): OptionalReference<ShortReference>

    public fun importOptionalInt(property: KProperty1<Input, Int?>): OptionalReference<IntReference>

    public fun importOptionalLong(
        property: KProperty1<Input, Long?>
    ): OptionalReference<LongReference>

    public fun importOptionalFloat(
        property: KProperty1<Input, Float?>
    ): OptionalReference<FloatReference>

    public fun importOptionalDouble(
        property: KProperty1<Input, Double?>
    ): OptionalReference<DoubleReference>

    public fun importOptionalChar(
        property: KProperty1<Input, Char?>
    ): OptionalReference<CharReference>

    public fun importOptionalString(
        property: KProperty1<Input, String?>
    ): OptionalReference<StringReference>

    public fun importOptionalByteArray(
        property: KProperty1<Input, ByteArray?>
    ): OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a handle. Only programs pass handles, since the client never has one.
     */
    public fun <T> importHandle(property: KProperty1<Input, ServerHandle<T>>): HandleReference<T>

    public fun <T> importResource(
        property: KProperty1<Input, ResourceHandle<T>>
    ): ResourceReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I

    /**
     * Imports a nullable model: a presence leaf, then the leaves of the model, each nullable.
     */
    public fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I>

    /**
     * Imports a defaulted nullable field, given even when `null`: a true presence, then its value.
     */
    public fun <T, I> importDefaulted(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I>

    /**
     * Imports a value of a type parameter of a function, as one leaf that holds the leaves of
     * [adapter].
     */
    public fun <T, I> importGeneric(property: KProperty1<Input, T>, adapter: ImportAdapter<T, I>): I

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, I> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, I>
    ): FlowReference<I>

    public fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a list, which travels whole with the other inputs.
     */
    public fun <T, I> importList(
        property: KProperty1<Input, List<T>>,
        adapter: ImportAdapter<T, I>
    ): ListReference<I>

    public fun <T, I> importSet(
        property: KProperty1<Input, Set<T>>,
        adapter: ImportAdapter<T, I>
    ): SetReference<I>

    public fun <K, V, KI, VI> importMap(
        property: KProperty1<Input, Map<K, V>>,
        key: ImportAdapter<K, KI>,
        value: ImportAdapter<V, VI>
    ): MapReference<KI, VI>

    public fun <T, I> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ImportAdapter<T, I>
    ): ArrayReference<I>

    /**
     * Imports a primitive array, like an `IntArray`, read through [elements] as the list of its
     * elements.
     */
    public fun <P, T, I> importPrimitiveArray(
        property: KProperty1<Input, P>,
        elements: (P) -> List<T>,
        adapter: ImportAdapter<T, I>
    ): ArrayReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a pair: the leaves of each part, in order.
     */
    public fun <A, B, AI, BI> importPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: ImportAdapter<A, AI>,
        second: ImportAdapter<B, BI>
    ): PairReference<AI, BI>

    public fun <A, B, C, AI, BI, CI> importTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: ImportAdapter<A, AI>,
        second: ImportAdapter<B, BI>,
        third: ImportAdapter<C, CI>
    ): TripleReference<AI, BI, CI>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a sealed value as one leaf: its case, then the leaves of that case.
     */
    public fun <M : Any> importSealed(
        property: KProperty1<Input, M>,
        type: SealedType<M>
    ): SealedReference<M>

    public fun <M : Any> importOptionalSealed(
        property: KProperty1<Input, M?>,
        type: SealedType<M>
    ): SealedReference<M?>

    /**
     * Imports a composite: the value is mapped, then imported like its transfer.
     */
    public fun <T, M : Mapper<*, *>, X, P> importComposite(
        property: KProperty1<Input, T>,
        mapper: Mapper<T, X>,
        transfer: InOutAdapter<X, P>
    ): CompositeReference<T, M>

    ///////////////////////////////////////////////////////////////////////////
    // Client callback
    ///////////////////////////////////////////////////////////////////////////

    public fun <F : Function<*>> importClientCallback(
        property: KProperty1<Input, F>,
        adapter: ClientCallbackAdapter<F>
    ): ClientCallbackReference<F>
}
