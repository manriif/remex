package shuttle.client.compiler.variables

public sealed interface Variable<T> {

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    public sealed interface Resolvable<T> : Variable<T>

    public sealed interface Resolved<T> : Variable<T>

    public sealed interface Loadable<T> : Resolved<T>

    public sealed interface Storable<T> : Variable<T>
}