package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.Orderable
import shuttle.client.dsl.range.Rangeable
import shuttle.client.dsl.range.CharReferenceRange

public abstract class CharReference internal constructor() :
    PrimitiveReferenceInternal<Char, CharReference>,
    Rangeable<CharReference, CharReferenceRange>,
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