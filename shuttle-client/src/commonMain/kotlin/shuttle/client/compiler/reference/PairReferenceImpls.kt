package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.resolved
import shuttle.reference.PairReference
import shuttle.reference.TripleReference

// A pair or a triple of program values, like Kotlin's. Its leaves are those of each part in
// order, so a program stores, compares and collects it like a model.

internal class PairReferenceImpl<A, B>(val first: A, val second: B) : PairReference<A, B>

internal class TripleReferenceImpl<A, B, C>(
    val first: A,
    val second: B,
    val third: C
) : TripleReference<A, B, C>

@Suppress("UNCHECKED_CAST")
internal val <A, B> PairReference<A, B>.impl: PairReferenceImpl<A, B>
    get() = resolved<PairReferenceImpl<*, *>>() as PairReferenceImpl<A, B>

@Suppress("UNCHECKED_CAST")
internal val <A, B, C> TripleReference<A, B, C>.impl: TripleReferenceImpl<A, B, C>
    get() = resolved<TripleReferenceImpl<*, *, *>>() as TripleReferenceImpl<A, B, C>
