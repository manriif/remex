package shuttle.client.compiler.references

public sealed interface Reference<T> {

    public sealed interface Resolvable<T> : Reference<T>

    public sealed interface Resolved<T> : Reference<T>

    public sealed interface Readable<T> : Reference<T>

    public sealed interface Writable<T> : Reference<T>

    public sealed interface ReadWrite<T> : Readable<T>, Writable<T>
}