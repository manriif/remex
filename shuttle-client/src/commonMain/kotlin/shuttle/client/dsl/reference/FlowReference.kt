package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.EnumerableInternal

public abstract class FlowReference<out E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    EnumerableInternal<E> {

    final override fun toString(): String = referenceToString()
}
