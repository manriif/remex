package shuttle.client.compiler.reference

import shuttle.client.imports.Importer

internal sealed interface ReferenceInternal<T> : Reference<T> {

    fun createImporter(): Importer<T>
}