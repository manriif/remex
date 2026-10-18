package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.EnumerableInternal
import shuttle.primitive.FlowCollectorPrimitive
import shuttle.primitive.FlowPrimitive

public abstract class FlowReference<out E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    FlowPrimitive<E>,
    TransferableReference,
    EnumerableInternal<E> {

    final override fun toString(): String = referenceToString()
}

public abstract class FlowCollectorReference<in E> internal constructor() :
    ReferenceInternal<FlowCollectorReference<E>>,
    FlowCollectorPrimitive<E> {

    final override fun toString(): String = referenceToString()
}