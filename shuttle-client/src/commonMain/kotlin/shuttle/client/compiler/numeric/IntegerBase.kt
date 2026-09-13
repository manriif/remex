@file:Suppress("FunctionName")

package shuttle.client.compiler.numeric

public sealed interface IntegerBase<I : IntegerBase<I>> : Numeric<I> {

    public fun ToByte(): Int8

    public fun ToShort(): Int16
}