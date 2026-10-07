package shuttle.client.compiler.reference

public sealed interface Reference<T> {

    public sealed interface Input<T> : Reference<T>

    public sealed interface Output<T> : Reference<T>

    public sealed interface Primitive<T, P> : Reference<P>
}