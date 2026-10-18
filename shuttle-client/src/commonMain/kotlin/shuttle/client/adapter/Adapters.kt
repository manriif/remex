package shuttle.client.adapter

import shuttle.adapters.Converter
import shuttle.adapters.Descriptor
import shuttle.adapters.DescriptorScope
import shuttle.adapters.ExportAdapter
import shuttle.adapters.Exporter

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
