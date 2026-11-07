@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.literal.LiteralScope
import shuttle.primitive.BuiltinPrimitive
import shuttle.primitive.OptionalPrimitive

public sealed interface Reference

// A nullable value of any kind. A non-null builtin is an optional of itself.
public sealed interface OptionalReference<T> : Reference, OptionalPrimitive<T> {

    public fun IsNull(): BooleanReference

    public fun IsNotNull(): BooleanReference

    // Like Kotlin's toString: the value, a model like a data class, "null" when absent.
    public fun ToString(): StringReference

    // The other value may be bare, like a model or Null.
    public infix fun Equals(other: OptionalPrimitive<T>): BooleanReference

    public infix fun NotEquals(other: OptionalPrimitive<T>): BooleanReference

    public infix fun OrElse(fallback: T): T

    public infix fun OrElse(fallback: OptionalPrimitive<T>): OptionalReference<T>

    public fun OrThrow(): T

    public fun <M> Map(transform: @BlockDsl LiteralScope.(T) -> M): OptionalReference<M>
}

public sealed interface BuiltinReference<P : BuiltinReference<P>> :
    OptionalReference<P>,
    BuiltinPrimitive {

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun IsNull(): BooleanReference

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun IsNotNull(): BooleanReference

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrElse(fallback: P): P

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrElse(fallback: OptionalPrimitive<P>): OptionalReference<P>

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrThrow(): P

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun <M> Map(transform: @BlockDsl LiteralScope.(P) -> M): OptionalReference<M>
}