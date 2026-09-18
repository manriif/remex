@file:Suppress("FunctionName")

package shuttle.client.compiler.literal

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.character.Character
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.number.Float32
import shuttle.client.compiler.number.Float64
import shuttle.client.compiler.number.Int16
import shuttle.client.compiler.number.Int32
import shuttle.client.compiler.number.Int64
import shuttle.client.compiler.number.Int8

@BlockDsl
public interface LiteralScope {

    public fun Literal(value: Boolean): Evaluation

    public fun Literal(value: Byte): Int8

    public fun Literal(value: Short): Int16

    public fun Literal(value: Int): Int32

    public fun Literal(value: Long): Int64

    public fun Literal(value: Float): Float32

    public fun Literal(value: Double): Float64

    public fun Literal(value: Char): Character
}