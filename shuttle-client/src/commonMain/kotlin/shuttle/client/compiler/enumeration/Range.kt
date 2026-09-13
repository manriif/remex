@file:Suppress("FunctionName")

package shuttle.client.compiler.enumeration

import shuttle.client.compiler.evaluation.Evaluation

public sealed interface Range<T> {

    public fun Contains(other: T): Evaluation
}