package shuttle.client.compiler.reference

public sealed interface Reference<T> {

    public sealed interface Primitive<T, P> : Reference<P>

    public sealed interface Optional<R: Reference<*>>
}