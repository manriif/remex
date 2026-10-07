@file:Suppress("FunctionName")

package shuttle.client.compiler.literal

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.char.CharReference
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ByteReference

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