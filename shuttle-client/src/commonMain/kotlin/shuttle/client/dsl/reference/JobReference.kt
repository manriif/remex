@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

public abstract class JobReference internal constructor() : ReferenceInternal<JobReference> {

    public abstract fun IsActive(): BooleanReference

    public abstract fun IsCompleted(): BooleanReference

    public abstract fun IsCancelled(): BooleanReference

    final override fun toString(): String = referenceToString()
}

public abstract class DeferredReference<out T : OptionalReference<*>> internal constructor() :
    JobReference(),
    DeferredReferenceInternal<T>