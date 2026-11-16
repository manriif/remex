@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.ReferenceInternal
import shuttle.client.compiler.reference.referenceToString
import shuttle.reference.BooleanReference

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