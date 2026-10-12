package shuttle.client.adapter

internal object UnitExportAdapter : ExportAdapter<Unit, Unit> {

    override fun ExportAdapter.DescriptorScope<Unit>.describe() = Unit

    override fun ExportAdapter.ConverterScope.convert(export: Unit) = Unit
}

internal object UnitImportAdapter : ImportAdapter<Unit, Unit> {

    override fun ImportAdapter.DescriptorScope<Unit>.describe() = Unit

    override fun ImportAdapter.ConverterScope<Unit>.convert() = Unit
}