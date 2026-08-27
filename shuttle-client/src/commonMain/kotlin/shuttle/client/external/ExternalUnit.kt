package shuttle.client.external

internal val UnitExporter = Exporter {}
internal val UnitImportDescriptor: ImportDescriptor<Unit> = {}
internal val UnitExportDescriptor: ExportDescriptor<Unit> = { UnitExporter }