package shuttle.client.function

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.UnitExportDescriptor
import shuttle.client.external.UnitExportFactory
import shuttle.client.external.UnitImportDescriptor
import shuttle.client.invocable.Invocable
import kotlin.properties.ReadOnlyProperty

public sealed interface FunctionFactory {

    public fun <Imports : Any, Exports : Any> creating(
        identifier: Short,
        importDescriptor: ImportDescriptor<Imports>,
        exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Imports : Any, Exports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>> = creating(
    identifier = identifier.identifier,
    importDescriptor = importDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun <Imports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importDescriptor: ImportDescriptor<Imports>,
): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Unit>> = creating(
    identifier = identifier.identifier,
    importDescriptor = importDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitExportFactory
)

public fun <Imports : Any> FunctionFactory.creating(
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports>,
): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Unit>> = creating(
    identifier = identifier,
    importDescriptor = importDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitExportFactory
)

public fun <Exports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
): ReadOnlyProperty<FunctionContainer, Invocable<Unit, Exports>> = creating(
    identifier = identifier.identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun <Exports : Any> FunctionFactory.creating(
    identifier: Short,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
): ReadOnlyProperty<FunctionContainer, Invocable<Unit, Exports>> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = exportDescriptor,
    exportFactory = exportFactory
)

public fun FunctionFactory.creating(
    identifier: FunctionIdentifier,
): ReadOnlyProperty<FunctionContainer, Invocable<Unit, Unit>> = creating(
    identifier = identifier.identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitExportFactory
)

public fun FunctionFactory.creating(
    identifier: Short,
): ReadOnlyProperty<FunctionContainer, Invocable<Unit, Unit>> = creating(
    identifier = identifier,
    importDescriptor = UnitImportDescriptor,
    exportDescriptor = UnitExportDescriptor,
    exportFactory = UnitExportFactory
)