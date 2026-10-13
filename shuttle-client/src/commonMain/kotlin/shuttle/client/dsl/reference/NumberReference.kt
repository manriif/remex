@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.NumberOperations

public sealed class NumberReference<T, N : NumberReference<T, N>> :
    PrimitiveReferenceInternal<T, N>,
    NumberOperations<N> {

    public abstract fun UnaryPlus(): N

    public operator fun unaryPlus(): N = UnaryPlus()
}