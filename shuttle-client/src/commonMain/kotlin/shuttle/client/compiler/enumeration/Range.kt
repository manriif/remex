@file:Suppress("FunctionName")

package shuttle.client.compiler.enumeration

import shuttle.client.compiler.evaluation.BooleanReference

public sealed interface Range<T> {

    public fun Contains(other: T): BooleanReference
}