package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.PairReference
import remex.reference.TripleReference

///////////////////////////////////////////////////////////////////////////
// Pair
///////////////////////////////////////////////////////////////////////////

/**
 * Adapts a `Pair` that an invocation takes, from the adapters of its parts. Remex uses it like
 * the companion of a model.
 *
 * Each part of a function input has an adapter that also describes, like every companion.
 */
@RemexGeneratedApi
public class PairInputAdapter<A, AI, B, BI, F, S>(
    private val first: F,
    private val second: S
) : ImportAdapter<Pair<A, B>, PairReference<AI, BI>>,
    Descriptor<PairReference<AI, BI>>
        where F : ImportAdapter<A, AI>, F : Descriptor<AI>,
              S : ImportAdapter<B, BI>, S : Descriptor<BI> {

    override fun Importer<Pair<A, B>>.create(): PairReference<AI, BI> =
        importPair(self(), first, second)

    override fun DescriptorScope<PairReference<AI, BI>>.describe() {
        pair(PairReference<AI, BI>::self, first, second)
    }
}

/**
 * Adapts a `Pair` that an invocation returns or emits, from the adapters of its parts. Remex uses
 * it like the companion of a model.
 */
@RemexGeneratedApi
public class PairOutputAdapter<A, AO, B, BO>(
    private val first: ExportAdapter<A, AO>,
    private val second: ExportAdapter<B, BO>
) : ExportAdapter<PairReference<A, B>, Pair<AO, BO>> {

    override fun Exporter<PairReference<A, B>>.describe(): PairReference<A, B> =
        exportPair(PairReference<A, B>::self, first, second)

    override fun Converter.convert(export: PairReference<A, B>): Pair<AO, BO> =
        export.pairValue(first, second)
}

///////////////////////////////////////////////////////////////////////////
// Triple
///////////////////////////////////////////////////////////////////////////

/**
 * Adapts a `Triple` that an invocation takes, from the adapters of its parts. Remex uses it like
 * the companion of a model.
 *
 * Each part of a function input has an adapter that also describes, like every companion.
 */
@RemexGeneratedApi
public class TripleInputAdapter<A, AI, B, BI, C, CI, F, S, T>(
    private val first: F,
    private val second: S,
    private val third: T
) : ImportAdapter<Triple<A, B, C>, TripleReference<AI, BI, CI>>,
    Descriptor<TripleReference<AI, BI, CI>>
        where F : ImportAdapter<A, AI>, F : Descriptor<AI>,
              S : ImportAdapter<B, BI>, S : Descriptor<BI>,
              T : ImportAdapter<C, CI>, T : Descriptor<CI> {

    override fun Importer<Triple<A, B, C>>.create(): TripleReference<AI, BI, CI> =
        importTriple(self(), first, second, third)

    override fun DescriptorScope<TripleReference<AI, BI, CI>>.describe() {
        triple(TripleReference<AI, BI, CI>::self, first, second, third)
    }
}

/**
 * Adapts a `Triple` that an invocation returns or emits, from the adapters of its parts. Remex
 * uses it like the companion of a model.
 */
@RemexGeneratedApi
public class TripleOutputAdapter<A, AO, B, BO, C, CO>(
    private val first: ExportAdapter<A, AO>,
    private val second: ExportAdapter<B, BO>,
    private val third: ExportAdapter<C, CO>
) : ExportAdapter<TripleReference<A, B, C>, Triple<AO, BO, CO>> {

    override fun Exporter<TripleReference<A, B, C>>.describe(): TripleReference<A, B, C> =
        exportTriple(TripleReference<A, B, C>::self, first, second, third)

    override fun Converter.convert(export: TripleReference<A, B, C>): Triple<AO, BO, CO> =
        export.tripleValue(first, second, third)
}
