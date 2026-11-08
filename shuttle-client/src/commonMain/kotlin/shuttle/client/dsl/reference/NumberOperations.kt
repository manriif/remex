@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.capability.numeric
import shuttle.reference.BooleanReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.NumberReference

// What every number has. A number compares with any other number, like in Kotlin.
public interface NumberOperations {

    public fun <N : NumberReference<N>> N.Inc(): N = numeric.Inc()

    public operator fun <N : NumberReference<N>> N.inc(): N = Inc()

    public fun <N : NumberReference<N>> N.Dec(): N = numeric.Dec()

    public operator fun <N : NumberReference<N>> N.dec(): N = Dec()

    public fun <N : NumberReference<N>> N.UnaryPlus(): N = numeric.UnaryPlus()

    public operator fun <N : NumberReference<N>> N.unaryPlus(): N = UnaryPlus()

    public fun <N : NumberReference<N>> N.UnaryMinus(): N = numeric.UnaryMinus()

    public operator fun <N : NumberReference<N>> N.unaryMinus(): N = UnaryMinus()

    public fun <N : NumberReference<N>> N.ToInt(): IntReference = numeric.ToInt()

    public fun <N : NumberReference<N>> N.ToLong(): LongReference = numeric.ToLong()

    public fun <N : NumberReference<N>> N.ToFloat(): FloatReference = numeric.ToFloat()

    public fun <N : NumberReference<N>> N.ToDouble(): DoubleReference = numeric.ToDouble()

    public infix fun <N : NumberReference<N>> N.LessThan(
        other: NumberReference<*>
    ): BooleanReference = numeric.LessThan(other)

    public infix fun <N : NumberReference<N>> N.LessThanOrEqual(
        other: NumberReference<*>
    ): BooleanReference = numeric.LessThanOrEqual(other)

    public infix fun <N : NumberReference<N>> N.GreaterThan(
        other: NumberReference<*>
    ): BooleanReference = numeric.GreaterThan(other)

    public infix fun <N : NumberReference<N>> N.GreaterThanOrEqual(
        other: NumberReference<*>
    ): BooleanReference = numeric.GreaterThanOrEqual(other)
}
