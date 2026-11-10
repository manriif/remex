package shuttle.client.adapter

import shuttle.reference.TripleReference
import shuttle.reference.PairReference
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import shuttle.adapter.Importer
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.SetReference
import shuttle.reference.OptionalReference
import shuttle.reference.FlowReference

public interface ReferenceImporter<Input> : Importer<Input> {

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I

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

    public fun <T, I> importList(
        property: KProperty1<Input, List<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): ListReference<I>

    public fun <T, I> importSet(
        property: KProperty1<Input, Set<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): SetReference<I>

    public fun <K, V, KI, VI> importMap(
        property: KProperty1<Input, Map<K, V>>,
        key: ReferenceImportAdapter<K, KI>,
        value: ReferenceImportAdapter<V, VI>
    ): MapReference<KI, VI>

    public fun <T, I> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ReferenceImportAdapter<T, I>
    ): ArrayReference<I>

    ///////////////////////////////////////////////////////////////////////////
    // Pair and Triple
    ///////////////////////////////////////////////////////////////////////////

    public fun <A, B, AI, BI> importPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>
    ): PairReference<AI, BI>

    public fun <A, B, C, AI, BI, CI> importTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>,
        third: ReferenceImportAdapter<C, CI>
    ): TripleReference<AI, BI, CI>

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    public fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ReferenceImportAdapter<T, I>
    ): OptionalReference<I>
}
