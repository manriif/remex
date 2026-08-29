package shuttle.client.program

import shuttle.client.compiler.references.Reference
import shuttle.client.external.Export
import kotlin.reflect.KProperty1

public sealed interface ProgramExport<Exports> {

    public interface Scope<Imports> {

        public fun <T> declare(
            ref: Reference.Exportable<Imports, T>,
            property: KProperty1<Imports, T>? = null
        ): Export<T>
    }
}