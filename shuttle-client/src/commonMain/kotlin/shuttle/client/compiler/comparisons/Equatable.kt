@file:Suppress("FunctionName")

package shuttle.client.compiler.comparisons

import shuttle.client.compiler.evaluation.Evaluation

public interface Equatable<T> {

    public fun Equals(): Evaluation
}