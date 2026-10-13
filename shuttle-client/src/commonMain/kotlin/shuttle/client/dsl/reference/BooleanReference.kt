@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

public abstract class BooleanReference internal constructor() :
    PrimitiveReferenceInternal<Boolean, BooleanReference> {

    public abstract infix fun And(other: BooleanReference): BooleanReference

    public abstract infix fun Or(other: BooleanReference): BooleanReference

    public abstract fun Not(): BooleanReference

    public operator fun not(): BooleanReference = Not()
}

///////////////////////////////////////////////////////////////////////////
// Condition
///////////////////////////////////////////////////////////////////////////

public typealias Condition = BooleanReference