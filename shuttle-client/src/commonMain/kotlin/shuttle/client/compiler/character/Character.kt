@file:Suppress("FunctionName")

package shuttle.client.compiler.character

import shuttle.client.compiler.comparison.Orderable
import shuttle.client.compiler.numeric.Int32

public sealed interface Character: Orderable<Character> {

    public val code: Int32

    public fun Inc(): Character

    public operator fun inc(): Character = Inc()

    public fun Dec(): Character

    public operator fun dec(): Character = Dec()

    public fun Plus(other: Int32): Int32

    public operator fun plus(other: Int32): Int32 = Plus(other)

    public fun Minus(other: Character): Int32

    public operator fun minus(other: Character): Int32 = Minus(other)

    public fun Minus(other: Int32): Character

    public operator fun minus(other: Int32): Character = Minus(other)
}