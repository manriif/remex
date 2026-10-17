package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.EnumerableInternal

public abstract class FlowReference<out E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    TransferableReference,
    EnumerableInternal<E> {

    final override fun toString(): String = referenceToString()
}

public abstract class FlowCollectorReference<in E> internal constructor() :
    ReferenceInternal<FlowCollectorReference<E>> {

    final override fun toString(): String = referenceToString()
}