@file:Suppress("FunctionName")

package shuttle.client.dsl.range

import shuttle.reference.BooleanReference


public interface Range<T> {

    public infix fun Contains(other: T): BooleanReference
}