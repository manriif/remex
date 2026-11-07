package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.dsl.enumerable.EnumerableInternal
import shuttle.primitive.FlowPrimitive

public abstract class FlowReference<out E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    FlowPrimitive<E>,
    EnumerableInternal<E> {

    // An element read from the iteration, so a derived flow builds its elements the same way.
    internal abstract fun element(iteration: StreamIteration): E

    final override fun toString(): String = referenceToString()
}