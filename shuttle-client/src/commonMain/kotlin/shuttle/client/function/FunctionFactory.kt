package shuttle.client.function

import kotlin.properties.ReadOnlyProperty

public sealed interface FunctionFactory {

    public fun <Import : Any, Input : Any, Output : Any, Export : Any> creating(
        identifier: FunctionIdentifier,
        importMapper: FunctionImportMapper<Import, Input>,
        exportMapper: FunctionExportMapper<Export, Output>,
        exportFactory: () -> Export
    ): ReadOnlyProperty<Any?, Function<Import, Input, Output, Export>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Import : Any, Input : Any, Output : Any, Export : Any> FunctionFactory.creating(
    identifier: Short,
    importMapper: FunctionImportMapper<Import, Input>,
    exportMapper: FunctionExportMapper<Export, Output>,
    exportFactory: () -> Export
): ReadOnlyProperty<Any?, Function<Import, Input, Output, Export>> = creating(
    identifier = DefaultFunctionIdentifier(identifier),
    importMapper = importMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory
)

public fun <Import : Any, Input : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importMapper: FunctionImportMapper<Import, Input>,
): ReadOnlyProperty<Any?, Function.Consumer<Import, Input>> = creating(
    identifier = identifier,
    importMapper = importMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)

public fun <Import : Any, Input : Any> FunctionFactory.creating(
    identifier: Short,
    importMapper: FunctionImportMapper<Import, Input>,
): ReadOnlyProperty<Any?, Function.Consumer<Import, Input>> = creating(
    identifier = identifier,
    importMapper = importMapper,
    exportMapper = UnitFunctionExportMapper,
    exportFactory = UnitFunctionExportFactory
)

public fun <Export : Any, Output : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    exportMapper: FunctionExportMapper<Export, Output>,
    exportFactory: () -> Export
): ReadOnlyProperty<Any?, Function.Supplier<Export, Output>> = creating(
    identifier = identifier,
    importMapper = UnitFunctionImportMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory
)

public fun <Export : Any, Output : Any> FunctionFactory.creating(
    identifier: Short,
    exportMapper: FunctionExportMapper<Export, Output>,
    exportFactory: () -> Export
): ReadOnlyProperty<Any?, Function.Supplier<Export, Output>> = creating(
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