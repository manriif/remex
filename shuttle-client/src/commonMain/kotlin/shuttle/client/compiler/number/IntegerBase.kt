@file:Suppress("FunctionName")

package shuttle.client.compiler.number

public sealed interface IntegerBase<N : IntegerBase<N>> {

    public fun ToByte(): Int8

    public fun ToShort(): Int16
}