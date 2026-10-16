@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.NumberOperations

public sealed class NumberReference<N : NumberReference<N>> :
    PrimitiveReferenceInternal<N>,
    NumberOperations<N> {

    final override fun toString(): String = referenceToString()
}
