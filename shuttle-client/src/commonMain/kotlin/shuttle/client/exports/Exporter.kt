package shuttle.client.exports

public fun interface Exporter<Export, Output> {

    public fun Scope.export(export: Export): Output

    public interface Scope {

        public val <T> Export<T>.value: T
    }
}