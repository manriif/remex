package shuttle.client.adapter

internal object UnitReferenceExportAdapter : ReferenceExportAdapter<Unit, Unit> {

    override fun ReferenceExportAdapter.DescriptorScope<Unit>.describe() = Unit

    override fun ReferenceExportAdapter.ConverterScope.convert(export: Unit) = Unit
}

internal object UnitReferenceImportAdapter : ReferenceImportAdapter<Unit, Unit> {

    override fun ReferenceImporter<Unit>.create() = Unit
}