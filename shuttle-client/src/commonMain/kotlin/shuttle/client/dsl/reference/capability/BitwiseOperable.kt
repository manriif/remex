@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.IntReference

public interface BitwiseOperable<N : BitwiseOperable<N>> {

    public infix fun And(other: N): N

    public infix fun Or(other: N): N

    public infix fun Xor(other: N): N

    public fun Inv(): N

    public infix fun Shl(bitCount: IntReference): N

    public infix fun Shr(bitCount: IntReference): N

    public infix fun Ushr(bitCount: IntReference): N
}