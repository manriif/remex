package shuttle.client.primitive

import shuttle.adapter.Converter
import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporter

internal object UnitReferenceAdapter :
    Descriptor<Unit>,
    ReferenceImportAdapter<Unit, Unit>,
    ExportAdapter<Unit, Unit> {

    override fun DescriptorScope<Unit>.describe() = Unit

    override fun Exporter<Unit>.describe() = Unit

    override fun Converter.convert(export: Unit) = Unit

    override fun ReferenceImporter<Unit>.create() = Unit
}