package shuttle.client.external

import shuttle.client.compiler.references.Reference

public fun interface Exporter<Exports> {

    public fun Scope.export(): Exports

    public interface Scope {

        public val <T> Reference<T>.value: T
    }
}