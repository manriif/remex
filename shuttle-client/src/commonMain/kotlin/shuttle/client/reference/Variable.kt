package shuttle.client.reference

public sealed interface Variable<T> {

    public sealed interface Mutable<T> : Variable<T>
}