@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.number

import shuttle.client.dsl.reference.IntReference

public interface BitwiseOperable<N : BitwiseOperable<N>> {

    public fun And(): N

    public fun Or(): N

    public fun Xor(): N

    public fun Inv(): N

    public fun Shl(bitCount: IntReference): N

    public fun Shr(bitCount: IntReference): N

    public fun Ushr(bitCount: IntReference): N
}