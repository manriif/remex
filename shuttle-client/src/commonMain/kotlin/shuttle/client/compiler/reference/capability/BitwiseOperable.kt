@file:Suppress("FunctionName")

package shuttle.client.compiler.reference.capability

import shuttle.reference.IntReference

internal interface BitwiseOperable<N> {

    infix fun And(other: N): N

    infix fun Or(other: N): N

    infix fun Xor(other: N): N

    fun Inv(): N

    infix fun Shl(bitCount: IntReference): N

    infix fun Shr(bitCount: IntReference): N

    infix fun Ushr(bitCount: IntReference): N
}