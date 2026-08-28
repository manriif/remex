package shuttle.client.external

internal val UnitInstantiator = Instantiator {}
internal val UnitImportDescriptor: ImportDescriptor<Unit> = {}
internal val UnitExportDescriptor: ExportDescriptor<Unit> = { UnitInstantiator }