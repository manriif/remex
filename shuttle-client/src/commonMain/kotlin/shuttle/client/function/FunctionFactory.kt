package shuttle.client.function

import kotlin.properties.ReadOnlyProperty

public sealed interface FunctionFactory {

    public fun <Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> creating(
        identifier: FunctionIdentifier,
        importMapper: FunctionImportMapper<Imports, Inputs>,
        exportMapper: FunctionExportMapper<Exports, Outputs>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<Any?, Function<Imports, Inputs, Outputs, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> FunctionFactory.creating(
    identifier: Short,
    importMapper: FunctionImportMapper<Imports, Inputs>,
    exportMapper: FunctionExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function<Imports, Inputs, Outputs, Exports>> = creating(
    identifier = DefaultFunctionIdentifier(identifier),
    importMapper = importMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory
)

public fun <Imports : Any, Inputs : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importMapper: FunctionImportMapper<Imports, Inputs>,
): ReadOnlyProperty<Any?, Function.Consumer<Imports, Inputs>> = creating(
    identifier = identifier,
    importMapper = importMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)

public fun <Imports : Any, Inputs : Any> FunctionFactory.creating(
    identifier: Short,
    importMapper: FunctionImportMapper<Imports, Inputs>,
): ReadOnlyProperty<Any?, Function.Consumer<Imports, Inputs>> = creating(
    identifier = identifier,
    importMapper = importMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)

public fun <Exports : Any, Outputs : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    exportMapper: FunctionExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function.Supplier<Exports, Outputs>> = creating(
    identifier = identifier,
    importMapper = UnitFunctionImportMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory
)

public fun <Exports : Any, Outputs : Any> FunctionFactory.creating(
    identifier: Short,
    exportMapper: FunctionExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function.Supplier<Exports, Outputs>> = creating(
    identifier = identifier,
    importMapper = UnitFunctionImportMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory
)

public fun FunctionFactory.creating(
    identifier: FunctionIdentifier,
): ReadOnlyProperty<Any?, Function.Void> = creating(
    identifier = identifier,
    importMapper = UnitFunctionImportMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)

public fun FunctionFactory.creating(
    identifier: Short,
): ReadOnlyProperty<Any?, Function.Void> = creating(
    identifier = identifier,
    importMapper = UnitFunctionImportMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)