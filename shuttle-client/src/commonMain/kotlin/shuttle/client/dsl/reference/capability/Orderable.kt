@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.BooleanReference

public interface Orderable<in T> {

    public infix fun LessThan(other: T): BooleanReference

    public infix fun LessThanOrEqual(other: T): BooleanReference

    public infix fun GreaterThan(other: T): BooleanReference

    public infix fun GreaterThanOrEqual(other: T): BooleanReference
}