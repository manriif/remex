package shuttle.client.reference

public sealed interface Variable<T> {

    public sealed interface Import<T>: Variable<T>

    public sealed interface Export<T> : Variable<T>
}