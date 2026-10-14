@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.NumberReference

public interface NumberOperations<N : NumberReference<*, N>> : Orderable<NumberReference<*, *>> {

    public fun Inc(): N

    public operator fun inc(): N = Inc()

    public fun Dec(): N

    public operator fun dec(): N = Dec()

    public fun UnaryPlus(): N

    public operator fun unaryPlus(): N = UnaryPlus()

    public fun UnaryMinus(): N

    public operator fun unaryMinus(): N = UnaryMinus()

    public fun ToInt(): IntReference

    public fun ToLong(): LongReference

    public fun ToFloat(): FloatReference

    public fun ToDouble(): DoubleReference
}