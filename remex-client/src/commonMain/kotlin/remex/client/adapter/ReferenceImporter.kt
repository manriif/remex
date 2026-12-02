package remex.client.adapter

import remex.reference.TripleReference
import remex.reference.PairReference
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import remex.adapter.Importer
import remex.reference.ArrayReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.SetReference
import remex.reference.OptionalReference
import remex.reference.FlowReference

/**
 * Imports the properties of a program input as references, for [ReferenceImportAdapter.create]. The
 * generated adapters call one function per property, by its kind.
 *
 * @param Input the type of the input
 */
public interface ReferenceImporter<Input> : Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a model with its [adapter].
     */
    public fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I

    /**
     * Imports a nullable model with the [adapter] of its value.
     */
    public fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ReferenceImportAdapter<T, I>
    ): OptionalReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a flow whose elements [adapter] adapts.
     */
    public fun <T, I> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): FlowReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a list whose elements [adapter] adapts.
     */
    public fun <T, I> importList(
        property: KProperty1<Input, List<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): ListReference<I>

    /**
     * Imports a set whose elements [adapter] adapts.
     */
    public fun <T, I> importSet(
        property: KProperty1<Input, Set<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): SetReference<I>

    /**
     * Imports a map whose keys [key] adapts and whose values [value] adapts.
     */
    public fun <K, V, KI, VI> importMap(
        property: KProperty1<Input, Map<K, V>>,
        key: ReferenceImportAdapter<K, KI>,
        value: ReferenceImportAdapter<V, VI>
    ): MapReference<KI, VI>

    /**
     * Imports an array whose elements [adapter] adapts.
     */
    public fun <T, I> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): ArrayReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Tuple
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Imports a pair whose parts [first] and [second] adapt.
     */
    public fun <A, B, AI, BI> importPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>
    ): PairReference<AI, BI>

    /**
     * Imports a triple whose parts [first], [second] and [third] adapt.
     */
    public fun <A, B, C, AI, BI, CI> importTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>,
        third: ReferenceImportAdapter<C, CI>
    ): TripleReference<AI, BI, CI>
}
