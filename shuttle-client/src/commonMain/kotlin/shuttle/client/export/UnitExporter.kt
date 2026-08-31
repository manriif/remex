package shuttle.client.export

internal object UnitExporter : Exporter<Unit, Unit> {

    override fun Exporter.Scope.export(export: Unit) = Unit
}