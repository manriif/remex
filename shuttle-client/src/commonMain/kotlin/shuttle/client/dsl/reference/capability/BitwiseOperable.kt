@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.IntReference

public interface BitwiseOperable<N : BitwiseOperable<N>> {

    public fun And(other: N): N

    public fun Or(other: N): N

    public fun Xor(other: N): N

    public fun Inv(): N

    public fun Shl(bitCount: IntReference): N

    public fun Shr(bitCount: IntReference): N

    public fun Ushr(bitCount: IntReference): N
}