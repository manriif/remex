@file:Suppress("FunctionName")

package shuttle.client.compiler.comparisons

import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.numbers.Int32

public interface Orderable<in T> {

    public infix fun Equals(other: T): Evaluation

    public infix fun NotEquals(other: T): Evaluation

    public infix fun GreaterThan(other: T): Evaluation

    public infix fun GreaterThanOrEqual(other: T): Evaluation

    public infix fun LessThan(other: T): Evaluation

    public infix fun LessThanOrEqual(other: T): Evaluation
}