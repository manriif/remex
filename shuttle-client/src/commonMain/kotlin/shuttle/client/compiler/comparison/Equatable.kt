@file:Suppress("FunctionName")

package shuttle.client.compiler.comparison

import shuttle.client.compiler.evaluation.Evaluation

public interface Equatable<T> {

    public fun Equals(other: T): Evaluation
}