package shuttle.client.exports

import shuttle.client.compiler.reference.ReferenceDescriptor

internal object UnitExportAdapter: ExportAdapter<Unit, Unit> {

    override fun ExportAdapter.Scope.convert(export: Unit) = Unit

    override fun ReferenceDescriptor.Scope<Unit>.describe() = Unit
}