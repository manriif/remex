@file:Suppress("FunctionName")

package remex.client.dsl.range

import remex.reference.BooleanReference


public interface Range<T> {

    public infix fun Contains(other: T): BooleanReference
}