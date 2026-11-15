@file:Suppress("FunctionName")

package shuttle.client.compiler.reference.capability

import shuttle.reference.BooleanReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.client.compiler.reference.resolved
import shuttle.reference.NumberReference

internal interface Numeric<N : NumberReference<N>> {

    fun Inc(): N

    fun Dec(): N

    fun UnaryPlus(): N

    fun UnaryMinus(): N

    fun ToInt(): IntReference

    fun ToLong(): LongReference

    fun ToFloat(): FloatReference

    fun ToDouble(): DoubleReference

    infix fun LessThan(other: NumberReference<*>): BooleanReference

    infix fun LessThanOrEqual(other: NumberReference<*>): BooleanReference

    infix fun GreaterThan(other: NumberReference<*>): BooleanReference

    infix fun GreaterThanOrEqual(other: NumberReference<*>): BooleanReference
}

@Suppress("UNCHECKED_CAST")
internal val <N : NumberReference<N>> N.numeric: Numeric<N>
    get() = resolved<Numeric<*>>() as Numeric<N>
