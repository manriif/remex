package shuttle.client.export

public fun interface ExportMapper<Export, Output> {

    public fun Scope.transform(export: Export): Output

    public interface Scope {

        public val <T> Export<T>.value: T
    }
}