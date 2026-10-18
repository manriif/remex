@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.literal.LiteralScope
import shuttle.primitive.BuiltinPrimitive
import shuttle.primitive.OptionalPrimitive

public sealed interface Reference

public sealed interface TransferableReference : Reference

public sealed interface OptionalReference<R : BuiltinReference<R>> :
    TransferableReference,
    OptionalPrimitive<R> {

    public fun IsNull(): BooleanReference

    public fun IsNotNull(): BooleanReference

    public fun ToString(): StringReference

    public infix fun Equals(other: OptionalReference<R>): BooleanReference

    public infix fun NotEquals(other: OptionalReference<R>): BooleanReference

    public infix fun OrElse(fallback: R): R

    public infix fun OrElse(fallback: OptionalReference<R>): OptionalReference<R>

    public fun OrThrow(): R

    public fun <M : BuiltinReference<M>> Map(
        transform: @BlockDsl LiteralScope.(R) -> M
    ): OptionalReference<M>
}

public sealed interface BuiltinReference<P : BuiltinReference<P>> :
    OptionalReference<P>,
    BuiltinPrimitive {

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun IsNull(): BooleanReference

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun IsNotNull(): BooleanReference

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: P): P

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: OptionalReference<P>): P

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrThrow(): P

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun <M : BuiltinReference<M>> Map(
        transform: @BlockDsl LiteralScope.(P) -> M
    ): M
}