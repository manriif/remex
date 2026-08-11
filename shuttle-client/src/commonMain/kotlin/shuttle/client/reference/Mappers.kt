package shuttle.client.reference

///////////////////////////////////////////////////////////////////////////
// Imports
///////////////////////////////////////////////////////////////////////////

public typealias RegularImportMapper<Imports, Inputs> =
        ImportMapper<Imports, Inputs, ImportMapper.Scope<Imports>>

public typealias ExtendedImportMapper<Imports, Inputs> =
        ImportMapper<Imports, Inputs, in ImportMapper.Scope.Extended<Imports>>

///////////////////////////////////////////////////////////////////////////
// Exports
///////////////////////////////////////////////////////////////////////////

public typealias RegularExportMapper<Exports, Outputs> =
        ExportMapper<Exports, Outputs, ExportMapper.Scope<Exports>>

public typealias ExtendedExportMapper<Exports, Outputs> =
        ExportMapper<Exports, Outputs, in ExportMapper.Scope.Extended<Exports>>

