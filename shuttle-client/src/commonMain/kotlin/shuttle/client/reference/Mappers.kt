package shuttle.client.reference

///////////////////////////////////////////////////////////////////////////
// Imports
///////////////////////////////////////////////////////////////////////////

public typealias RegularImportMapper<Import, Input> = 
        ImportMapper<Import, Input, ImportMapper.Scope<Import>>

public typealias ExtendedImportMapper<Import, Input> = 
        ImportMapper<Import, Input, in ImportMapper.Scope.Extended<Import>>

///////////////////////////////////////////////////////////////////////////
// Exports
///////////////////////////////////////////////////////////////////////////

public typealias RegularExportMapper<Export, Output> =
        ExportMapper<Export, Output, ExportMapper.Scope<Export>>

public typealias ExtendedExportMapper<Export, Output> =
        ExportMapper<Export, Output, in ExportMapper.Scope.Extended<Export>>

