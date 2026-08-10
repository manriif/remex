package shuttle.client.function

import shuttle.client.reference.RegularExportMapper
import shuttle.client.reference.RegularImportMapper

/**
 * Map [Import] to [Input].
 */
public typealias FunctionImportMapper<Import, Input> = RegularImportMapper<Import, Input>

/**
 * Map [Export] to [Output].
 */
public typealias FunctionExportMapper<Export, Output> = RegularExportMapper<Export, Output>