@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

public sealed interface Reference<T> {

    public fun Equals(other: Reference<*>): BooleanReference
}

public sealed interface PrimitiveReference<T, P> : Reference<P>

public sealed interface OptionalReference<R : Reference<*>> {

    public fun OrElse(fallback: R): R
}