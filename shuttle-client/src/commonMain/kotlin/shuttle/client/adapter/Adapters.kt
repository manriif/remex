package shuttle.client.adapter

import shuttle.adapter.Converter
import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter

internal object UnitExportAdapter : ExportAdapter<Unit, Unit> {

    override fun Exporter<Unit>.describe() = Unit

    override fun Converter.convert(export: Unit) = Unit
}

internal object UnitReferenceImportAdapter : ReferenceImportAdapter<Unit, Unit> {

    override fun ReferenceImporter<Unit>.create() = Unit
}

internal object UnitDescriptor : Descriptor<Unit> {

    override fun DescriptorScope<Unit>.describe() = Unit
}
