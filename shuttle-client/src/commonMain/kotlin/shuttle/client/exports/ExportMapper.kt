package shuttle.client.exports

import kotlin.reflect.KProperty1

public interface ExportMapper<Export, Output> {

    public fun PropertyScope<Export, Output>.associate()

    public fun ValueScope.transform(export: Export): Output

    ///////////////////////////////////////////////////////////////////////////
    // Scopes
    ///////////////////////////////////////////////////////////////////////////

    public interface PropertyScope<E, O> {

        public fun <T> associate(
            outputProperty: KProperty1<O, T>,
            exportProperty: KProperty1<E, Export<T>>
        )
    }

    public interface ValueScope {

        public val <T> Export<T>.value: T
    }
}