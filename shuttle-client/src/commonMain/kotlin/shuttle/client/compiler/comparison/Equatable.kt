@file:Suppress("FunctionName")

package shuttle.client.compiler.comparison

import shuttle.client.compiler.evaluation.BooleanReference

public interface Equatable<T> {

    public fun Equals(other: T): BooleanReference
}