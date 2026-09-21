@file:Suppress("FunctionName")

package shuttle.client.compiler.character

import shuttle.client.compiler.comparison.Orderable
import shuttle.client.compiler.number.Int32
import shuttle.client.compiler.reference.PrimitiveReference

public sealed class Character : Orderable<Character>, PrimitiveReference<Char> {

    public abstract val code: Int32

    public abstract fun Inc(): Character

    public operator fun inc(): Character = Inc()

    public abstract fun Dec(): Character

    public operator fun dec(): Character = Dec()

    public abstract fun Plus(other: Int32): Int32

    public operator fun plus(other: Int32): Int32 = Plus(other)

    public abstract fun Minus(other: Character): Int32

    public operator fun minus(other: Character): Int32 = Minus(other)

    public abstract fun Minus(other: Int32): Character

    public operator fun minus(other: Int32): Character = Minus(other)
}