@file:Suppress("FunctionName")

package shuttle.client.compiler.evaluation

import shuttle.client.compiler.reference.PrimitiveInternal

public sealed class BooleanReference : PrimitiveInternal<Boolean, BooleanReference> {

    public abstract infix fun And(other: BooleanReference): BooleanReference

    public abstract infix fun Or(other: BooleanReference): BooleanReference

    public abstract fun Not(): BooleanReference

    public operator fun not(): BooleanReference = Not()
}