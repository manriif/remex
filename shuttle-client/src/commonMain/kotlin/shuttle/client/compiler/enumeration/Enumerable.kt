package shuttle.client.compiler.enumeration

public sealed interface Enumerable<T> {

    public sealed interface Progression<T> : Enumerable<T>

    public sealed interface Stream<T> : Enumerable<T>
}