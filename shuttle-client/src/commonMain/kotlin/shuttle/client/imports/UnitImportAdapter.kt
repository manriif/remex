package shuttle.client.imports

import shuttle.client.compiler.reference.ReferenceDescriptor

internal object UnitImportAdapter : FunctionImportAdapter<Unit, Unit> {

    override fun ImportAdapter.Scope<Unit>.convert() = Unit

    override fun ReferenceDescriptor.Scope<Unit>.describe() = Unit
}