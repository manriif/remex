package remex.adapter

import remex.reference.HandleReference
import kotlin.reflect.KProperty1
import remex.annotation.RemexGeneratedApi
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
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

/**
 * Lays out the fields of an export twin, for [ExportDescriptor.describe]. Each kind of field has
 * its own function, which takes the property of the field and returns its value for the twin.
 *
 * @param Export the type of the twin
 */
@RemexGeneratedApi
public interface Exporter<Export> {

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    public fun exportBoolean(property: KProperty1<Export, BooleanReference>): BooleanReference

    public fun exportByte(property: KProperty1<Export, ByteReference>): ByteReference

    public fun exportShort(property: KProperty1<Export, ShortReference>): ShortReference

    public fun exportInt(property: KProperty1<Export, IntReference>): IntReference

    public fun exportLong(property: KProperty1<Export, LongReference>): LongReference

    public fun exportFloat(property: KProperty1<Export, FloatReference>): FloatReference

    public fun exportDouble(property: KProperty1<Export, DoubleReference>): DoubleReference

    public fun exportChar(property: KProperty1<Export, CharReference>): CharReference

    public fun exportString(property: KProperty1<Export, StringReference>): StringReference

    public fun exportByteArray(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference>

    public fun exportOptionalByte(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference>

    public fun exportOptionalShort(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference>

    public fun exportOptionalInt(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference>

    public fun exportOptionalLong(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference>

    public fun exportOptionalFloat(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference>

    public fun exportOptionalDouble(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference>

    public fun exportOptionalChar(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference>

    public fun exportOptionalString(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference>

    public fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> exportHandle(
        property: KProperty1<Export, HandleReference<T>>
    ): HandleReference<T>

    public fun <T> exportResource(
        property: KProperty1<Export, ResourceReference<T>>
    ): ResourceReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> exportModel(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T

    public fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalReference<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalReference<T>

    /**
     * Exports a value of a type parameter of a function, which the server holds without its type.
     * It is one leaf, a sealed value of a single case that holds the leaves of [adapter].
     */
    public fun <T> exportGeneric(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Exports a flow, which leaves as the closure that the server runs at each collection.
     */
    public fun <T> exportFlow(
        property: KProperty1<Export, FlowReference<T>>,
        adapter: ExportAdapter<T, *>
    ): FlowReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Exports a list, which leaves whole, its elements described by [adapter].
     */
    public fun <T> exportList(
        property: KProperty1<Export, ListReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ListReference<T>

    public fun <T> exportSet(
        property: KProperty1<Export, SetReference<T>>,
        adapter: ExportAdapter<T, *>
    ): SetReference<T>

    public fun <K, V> exportMap(
        property: KProperty1<Export, MapReference<K, V>>,
        key: ExportAdapter<K, *>,
        value: ExportAdapter<V, *>
    ): MapReference<K, V>

    public fun <T> exportArray(
        property: KProperty1<Export, ArrayReference<T>>,
        adapter: ExportAdapter<T, *>
    ): ArrayReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    public fun <A, B> exportPair(
        property: KProperty1<Export, PairReference<A, B>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>
    ): PairReference<A, B>

    public fun <A, B, C> exportTriple(
        property: KProperty1<Export, TripleReference<A, B, C>>,
        first: ExportAdapter<A, *>,
        second: ExportAdapter<B, *>,
        third: ExportAdapter<C, *>
    ): TripleReference<A, B, C>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Exports a sealed value as one leaf: its case, then the leaves of that case.
     */
    public fun <M> exportSealed(
        property: KProperty1<Export, SealedReference<M>>,
        type: SealedType<M>
    ): SealedReference<M>

    public fun <M> exportOptionalSealed(
        property: KProperty1<Export, SealedReference<M?>>,
        type: SealedType<M>
    ): SealedReference<M?>

    public fun <T, M : Mapper<*, *>, P> exportComposite(
        property: KProperty1<Export, CompositeReference<T, M>>,
        mapper: Mapper<T, *>,
        transfer: InOutAdapter<*, P>
    ): CompositeReference<T, M>
}
