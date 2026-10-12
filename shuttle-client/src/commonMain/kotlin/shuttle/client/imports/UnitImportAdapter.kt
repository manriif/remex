package shuttle.client.imports

internal object UnitImportAdapter : ImportAdapter<Unit, Unit> {

    override fun ImportAdapter.ConverterScope<Unit>.convert() = Unit
}