@file:Suppress("FunctionName")

package shuttle.client.compiler.primitive.char

import shuttle.client.compiler.comparison.Orderable
import shuttle.client.compiler.enumeration.RangeSource
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.reference.PrimitiveReference

public sealed class CharReference :
    PrimitiveReference<Char, CharReference>,
    RangeSource<CharReference, CharacterRange>,
    Orderable<CharReference> {

    public abstract val code: IntReference

    public abstract fun Inc(): CharReference

    public operator fun inc(): CharReference = Inc()

    public abstract fun Dec(): CharReference

    public operator fun dec(): CharReference = Dec()

    public abstract fun Plus(other: IntReference): IntReference

    public operator fun plus(other: IntReference): IntReference = Plus(other)

    public abstract fun Minus(other: CharReference): IntReference

    public operator fun minus(other: CharReference): IntReference = Minus(other)

    public abstract fun Minus(other: IntReference): CharReference

    public operator fun minus(other: IntReference): CharReference = Minus(other)
}