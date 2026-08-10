package shuttle.client.reference

public sealed interface Variable<T> {

    public sealed interface Input<T>: Variable<T>

    public sealed interface Output<T> : Variable<T>
}