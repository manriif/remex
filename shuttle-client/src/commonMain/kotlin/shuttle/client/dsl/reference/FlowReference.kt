package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.EnumerableInternal
import shuttle.primitive.FlowPrimitive

public abstract class FlowReference<out E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    FlowPrimitive<E>,
    EnumerableInternal<E> {

    final override fun toString(): String = referenceToString()
}