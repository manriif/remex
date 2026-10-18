package shuttle.client.dsl.reference

import shuttle.primitive.FlowCollectorPrimitive

public abstract class FlowCollectorReference<in E> internal constructor() :
    ReferenceInternal<FlowCollectorReference<E>>,
    FlowCollectorPrimitive<E> {

    final override fun toString(): String = referenceToString()
}