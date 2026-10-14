@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference

@BlockDsl
public interface LiteralScope {

    public fun Literal(value: Boolean): BooleanReference

    public fun Literal(value: Byte): ByteReference

    public fun Literal(value: Short): ShortReference

    public fun Literal(value: Int): IntReference

    public fun Literal(value: Long): LongReference

    public fun Literal(value: Float): FloatReference

    public fun Literal(value: Double): DoubleReference

    public fun Literal(value: Char): CharReference
}