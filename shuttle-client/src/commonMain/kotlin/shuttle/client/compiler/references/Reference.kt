package shuttle.client.compiler.references

public sealed interface Reference<T> {

    public sealed interface Exportable<T>: Reference<T>

    public sealed interface Argument<T> : Reference<T>

    public sealed interface Input<T> : Argument<T>

    public sealed interface Output<T> : Argument<T>, Exportable<T>

    public sealed interface Readable<T> : Argument<T>, Exportable<T>

    public sealed interface Writable<T> : Reference<T>

    public sealed interface ReadWrite<T> : Readable<T>, Writable<T>
}