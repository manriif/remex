@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.reference.BooleanReference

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
