package shuttle.client.program

import shuttle.client.reference.ExtendedExportMapper
import shuttle.client.reference.ExtendedImportMapper

/**
 * Map [Imports] to [Inputs].
 */
public typealias ProgramImportsMapper<Imports, Inputs> = ExtendedImportMapper<Imports, Inputs>

/**
 * Map [Exports] to [Outputs].
 */
public typealias ProgramExportsMapper<Exports, Outputs> = ExtendedExportMapper<Exports, Outputs>