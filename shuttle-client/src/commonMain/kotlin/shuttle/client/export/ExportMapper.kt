package shuttle.client.export

public fun interface ExportMapper<Exports, Output> {

    public fun Scope.transform(exports: Exports): Output

    public interface Scope {

        public val <T> Export<T>.value: T
    }
}