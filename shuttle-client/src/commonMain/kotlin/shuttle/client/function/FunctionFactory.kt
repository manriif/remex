package shuttle.client.function

import kotlin.properties.ReadOnlyProperty

public sealed interface FunctionFactory {

    public fun <Imports : Any, Exports : Any> creating(
        identifier: FunctionIdentifier,
        importDescriptor: ImportDescriptor<Imports>,
        exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<Any?, Function<Imports, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Imports : Any, Exports : Any> FunctionFactory.creating(
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function<Imports, Exports>> = creating(
    identifier = FunctionIdentifierImpl(identifier),
    importDescriptor = importDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun <Imports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importDescriptor: ImportDescriptor<Imports, Inputs>,
): ReadOnlyProperty<Any?, Function<Imports, Unit>> = creating(
    identifier = identifier,
    importDescriptor = importDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitFunctionExportFactory
)

public fun <Imports : Any> FunctionFactory.creating(
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports, Inputs>,
): ReadOnlyProperty<Any?, Function.Consumer<Imports, Inputs>> = creating(
    identifier = identifier,
    importDescriptor = importDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitFunctionExportFactory
)

public fun <Exports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    exportDescriptor: ExportDescriptor<Exports, Outputs>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function.Supplier<Exports, Outputs>> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun <Exports : Any> FunctionFactory.creating(
    identifier: Short,
    exportDescriptor: ExportDescriptor<Exports, Outputs>,
    exportFactory: () -> Exports
): ReadOnlyProperty<Any?, Function.Supplier<Exports, Outputs>> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun FunctionFactory.creating(
    identifier: FunctionIdentifier,
): ReadOnlyProperty<Any?, Function<Unit, Unit>> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitFunctionExportFactory
)

public fun FunctionFactory.creating(
    identifier: Short,
): ReadOnlyProperty<Any?, Function.Void> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitFunctionExportFactory
)