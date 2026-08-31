package shuttle.client.invocable

import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.import.Importer

internal val UnitExportMapper = ExportMapper<Unit, Unit> {}
internal val UnitImporter: Importer<Unit> = {}
internal val UnitExporter: Exporter<Unit> = {}