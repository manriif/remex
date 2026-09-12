package shuttle.client.compiler.numbers

import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.references.Reference

public sealed interface NumericRange<T : Number> {

    public fun contains(other: Reference.Argument<T>): Evaluation
}