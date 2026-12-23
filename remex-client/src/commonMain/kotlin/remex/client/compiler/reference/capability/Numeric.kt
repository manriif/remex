@file:Suppress("FunctionName")

package remex.client.compiler.reference.capability

import remex.client.compiler.reference.resolved
import remex.reference.BooleanReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.NumberReference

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
