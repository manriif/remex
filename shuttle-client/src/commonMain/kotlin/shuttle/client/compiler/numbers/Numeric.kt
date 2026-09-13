@file:Suppress("FunctionName")

package shuttle.client.compiler.numbers

import shuttle.client.compiler.comparisons.Orderable

public sealed interface Numeric<N : Numeric<N>> : Orderable<Numeric<*>> {

    public fun Inc(): N

    public operator fun inc(): N = Inc()

    public fun Dec(): N

    public operator fun dec(): N = Dec()

    public fun UnaryPlus(): N

    public operator fun unaryPlus(): N = UnaryPlus()

    public fun UnaryMinus(): N

    public operator fun unaryMinus(): N = UnaryMinus()

    public fun ToInt(): Int32

    public fun ToLong(): Int64

    public fun ToFloat(): Float32

    public fun ToDouble(): Float64
}