package remex.client.adapter

import remex.adapter.Converter
import remex.adapter.Descriptor
import remex.adapter.DescriptorScope
import remex.adapter.ExportAdapter
import remex.adapter.Exporter

internal object UnitReferenceAdapter :
    Descriptor<Unit>,
    ReferenceImportAdapter<Unit, Unit>,
    ExportAdapter<Unit, Unit> {

    override fun DescriptorScope<Unit>.describe() = Unit

    override fun Exporter<Unit>.describe() = Unit

    override fun Converter.convert(export: Unit) = Unit

    override fun ReferenceImporter<Unit>.create() = Unit
}