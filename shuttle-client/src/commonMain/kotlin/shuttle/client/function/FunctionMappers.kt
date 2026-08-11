package shuttle.client.function

import shuttle.client.reference.RegularExportMapper
import shuttle.client.reference.RegularImportMapper

/**
 * Map [Imports] to [Inputs].
 */
public typealias FunctionImportMapper<Imports, Inputs> = RegularImportMapper<Imports, Inputs>

/**
 * Map [Exports] to [Outputs].
 */
public typealias FunctionExportMapper<Exports, Outputs> = RegularExportMapper<Exports, Outputs>