@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.primitive.BooleanPrimitive

public abstract class BooleanReference internal constructor() :
    BuiltinReferenceInternal<BooleanReference>,
    BooleanPrimitive {

    public abstract infix fun And(other: BooleanReference): BooleanReference

    public abstract infix fun Or(other: BooleanReference): BooleanReference

    public abstract fun Not(): BooleanReference

    public operator fun not(): BooleanReference = Not()

    final override fun toString(): String = referenceToString()
}

///////////////////////////////////////////////////////////////////////////
// Condition
///////////////////////////////////////////////////////////////////////////

public typealias Condition = BooleanReference