@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.reference.BooleanReference

public interface BooleanOperations {

    public infix fun BooleanReference.And(other: BooleanReference): BooleanReference =
        impl.And(other)

    public infix fun BooleanReference.Or(other: BooleanReference): BooleanReference = impl.Or(other)

    public fun BooleanReference.Not(): BooleanReference = impl.Not()

    public operator fun BooleanReference.not(): BooleanReference = Not()
}

///////////////////////////////////////////////////////////////////////////
// Condition
///////////////////////////////////////////////////////////////////////////

public typealias Condition = BooleanReference
