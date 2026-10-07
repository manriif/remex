@file:Suppress("FunctionName")

package shuttle.client.compiler.comparison

import shuttle.client.compiler.evaluation.BooleanReference

public interface Orderable<in T> {

    public infix fun Equals(other: T): BooleanReference

    public infix fun NotEquals(other: T): BooleanReference

    public infix fun LessThan(other: T): BooleanReference

    public infix fun LessThanOrEqual(other: T): BooleanReference

    public infix fun GreaterThan(other: T): BooleanReference

    public infix fun GreaterThanOrEqual(other: T): BooleanReference
}