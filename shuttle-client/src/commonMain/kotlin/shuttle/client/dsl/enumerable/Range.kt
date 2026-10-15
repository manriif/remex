@file:Suppress("FunctionName")

package shuttle.client.dsl.enumerable

import shuttle.client.dsl.reference.BooleanReference

public interface Range<T> {

    public infix fun Contains(other: T): BooleanReference
}