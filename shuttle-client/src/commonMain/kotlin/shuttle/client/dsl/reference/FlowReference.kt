package shuttle.client.dsl.reference

import shuttle.client.dsl.enumerable.EnumerableInternal

public abstract class FlowReference<E> internal constructor() :
    ReferenceInternal<FlowReference<E>>,
    EnumerableInternal<E>