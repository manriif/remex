@file:Suppress("FunctionName")

package shuttle.client.compiler.number

public sealed interface Integer<N : Integer<N>> : IntegerBase<N> {

    public fun And(): N

    public fun Or(): N

    public fun Xor(): N

    public fun Inv(): N

    public fun Shl(bitCount: Int32): N

    public fun Shr(bitCount: Int32): N

    public fun Ushr(bitCount: Int32): N
}