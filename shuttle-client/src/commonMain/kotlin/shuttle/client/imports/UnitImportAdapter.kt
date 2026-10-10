package shuttle.client.imports

internal object UnitImportAdapter : ImportAdapter<Unit, Unit> {

    override fun ImportAdapter.Scope<Unit>.convert() = Unit
}