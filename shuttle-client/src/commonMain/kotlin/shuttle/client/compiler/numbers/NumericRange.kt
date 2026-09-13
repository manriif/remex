@file:Suppress("FunctionName")

package shuttle.client.compiler.numbers

import shuttle.client.compiler.evaluation.Evaluation

public sealed interface NumericRange<N: Numeric<N>> {

    public fun Contains(other: N): Evaluation
}