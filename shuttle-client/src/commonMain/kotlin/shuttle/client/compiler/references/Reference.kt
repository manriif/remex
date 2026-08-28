package shuttle.client.compiler.references

public sealed interface Reference<Imports, T> {

    public typealias Root<Imports> = Reference<Imports, Imports>

    public sealed interface Variable<Imports, T>: Reference<Imports, T> {

        public sealed interface Loadable<Imports, T>: Variable<Imports, T>
        
        public sealed interface Storable<Imports, T>: Variable<Imports, T>
    }
}