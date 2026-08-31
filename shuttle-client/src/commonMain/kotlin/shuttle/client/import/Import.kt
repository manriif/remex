package shuttle.client.import

public sealed interface Import<T> {

    public sealed interface Resolvable<T>: Import<T>

    public sealed interface Resolved<T>: Import<T>
}