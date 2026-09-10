package shuttle.client.compiler.references

public sealed interface Reference<T> {

    public sealed interface Exportable<T> : Reference<T>

    public sealed interface Argument<T> : Reference<T>

    public sealed interface Input<T> : Argument<T>

    public sealed interface Output<T> : Argument<T>, Exportable<T>

    public sealed interface Primitive<T> : Argument<T>, Exportable<T>
}