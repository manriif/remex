package shuttle.client.compiler.references

public sealed interface Reference<Imports, T> {

    public typealias Root<Imports> = Resolvable<Imports, Imports>

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    public sealed interface Resolvable<Imports, T> : Reference<Imports, T>

    public sealed interface Exportable<Imports, T> : Reference<Imports, T>

    public sealed interface Importable<Imports, T> : Reference<Imports, T>
}