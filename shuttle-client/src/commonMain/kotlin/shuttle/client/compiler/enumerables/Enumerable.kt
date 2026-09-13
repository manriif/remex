package shuttle.client.compiler.enumerables

public sealed interface Enumerable<T> {

    public sealed interface Progression<T> : Enumerable<T>

    public sealed interface Stream<T> : Enumerable<T>
}