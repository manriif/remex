@file:Suppress("FunctionName")

package shuttle.client.compiler.numeric

public sealed interface Integer<I : Integer<I>> : IntegerBase<I> {

    public fun And(): I

    public fun Or(): I

    public fun Xor(): I

    public fun Inv(): I

    public fun Shl(bitCount: Int32): I

    public fun Shr(bitCount: Int32): I

    public fun Ushr(bitCount: Int32): I
}