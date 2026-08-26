package shuttle.client.reference

public sealed interface Reference<T> {

    public sealed interface Resolvable<T> : Reference<T>

    public sealed interface Variable<T> : Reference<T>
}