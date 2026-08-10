package shuttle.client.program

import shuttle.client.reference.ExtendedExportMapper
import shuttle.client.reference.ExtendedImportMapper

/**
 * Map [Import] to [Input].
 */
public typealias ProgramImportMapper<Import, Input> = ExtendedImportMapper<Import, Input>

/**
 * Map [Export] to [Output].
 */
public typealias ProgramExportMapper<Export, Output> = ExtendedExportMapper<Export, Output>