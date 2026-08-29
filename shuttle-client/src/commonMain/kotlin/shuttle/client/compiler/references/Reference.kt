package shuttle.client.compiler.references

public sealed interface Reference<Imports, T> {

    public typealias Root<Imports> = Resolvable<Imports, Imports>

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    public sealed interface Exportable<Imports, T> : Reference<Imports, T>

    public sealed interface Resolvable<Imports, T>: Reference<Imports, T>

    public sealed interface Local<Imports, T> : Exportable<Imports, T>

    public sealed interface Imported<Imports, T> : Exportable<Imports, T>
}