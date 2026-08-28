package shuttle.client.external

import shuttle.client.compiler.references.Exportable

public fun interface Instantiator<Exports> {

    public fun Scope.instantiate(): Exports

    public interface Scope {

        public val <T> Exportable<T>.value: T
    }
}