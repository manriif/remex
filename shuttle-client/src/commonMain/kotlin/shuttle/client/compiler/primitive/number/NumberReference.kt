@file:Suppress("FunctionName")

package shuttle.client.compiler.primitive.number

public sealed interface NumberReference<N : NumberReference<N>> :
    NumberReferenceBase {

    public fun Inc(): N

    public operator fun inc(): N = Inc()

    public fun Dec(): N

    public operator fun dec(): N = Dec()

    public fun UnaryPlus(): N

    public operator fun unaryPlus(): N = UnaryPlus()

    public fun UnaryMinus(): N

    public operator fun unaryMinus(): N = UnaryMinus()
}