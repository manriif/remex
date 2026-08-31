package shuttle.client.import

internal object UnitImporter: Importer<Unit, Unit> {

    override fun Importer.Scope<Unit>.import() = Unit
}