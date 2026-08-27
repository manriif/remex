package shuttle.client.external

import shuttle.client.compiler.references.Reference

internal class ExporterScope : Exporter.Scope {

    override val <T> Reference<T>.value: T
        get() = TODO("Not yet implemented")
}