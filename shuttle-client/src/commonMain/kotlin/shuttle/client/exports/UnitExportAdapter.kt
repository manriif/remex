package shuttle.client.exports

internal object UnitExportAdapter : ExportAdapter<Unit, Unit> {

    override fun ExportAdapter.DescriptorScope<Unit>.describe() = Unit

    override fun ExportAdapter.ConverterScope.convert(export: Unit) = Unit
}