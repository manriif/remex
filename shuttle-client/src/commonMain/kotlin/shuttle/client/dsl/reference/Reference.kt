@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.literal.LiteralScope

public sealed interface Reference<R> {

    public infix fun Equals(other: R): BooleanReference

    public infix fun NotEquals(other: R): BooleanReference
}

public sealed interface PrimitiveReference<P : PrimitiveReference<P>> : Reference<P> {

    public fun AsOptional(): OptionalReference<P>
}

public sealed interface OptionalReference<R : PrimitiveReference<R>> :
    Reference<OptionalReference<R>> {

    public fun IsNull(): BooleanReference

    public fun IsNotNull(): BooleanReference

    public infix fun Equals(other: R): BooleanReference

    public infix fun NotEquals(other: R): BooleanReference

    public infix fun OrElse(fallback: R): R

    public infix fun OrElse(fallback: OptionalReference<R>): OptionalReference<R>

    public fun OrThrow(): R

    public fun <M : PrimitiveReference<M>> Map(
        transform: @BlockDsl LiteralScope.(R) -> M
    ): OptionalReference<M>
}