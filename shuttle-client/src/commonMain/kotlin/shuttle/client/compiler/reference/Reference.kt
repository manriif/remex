package shuttle.client.compiler.reference

public sealed interface Reference<T> {

    public sealed interface Optional<R: Reference<*>>

    public sealed interface Primitive<T, P> : Reference<P>
}