@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal
import remex.client.compiler.reference.referenceToString
import remex.reference.BooleanReference

public abstract class JobReference internal constructor() : ReferenceInternal<JobReference> {

    public abstract fun IsActive(): BooleanReference

    public abstract fun IsCompleted(): BooleanReference

    public abstract fun IsCancelled(): BooleanReference

    final override fun toString(): String = referenceToString()
}

public abstract class DeferredReference<out T> internal constructor() : JobReference() {

    // What the task gives, read back once awaited. Null when it never gives a value, like a task
    // that always throws, which Kotlin types Nothing.
    internal abstract val result: T?
}