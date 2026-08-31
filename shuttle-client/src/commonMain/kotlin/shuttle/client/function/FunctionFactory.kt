package shuttle.client.function

import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.import.Importer
import shuttle.client.invocable.Invocable

public sealed interface FunctionFactory {

    public fun <Imports : Any, Exports : Any, Output : Any> creating(
        identifier: Short,
        importer: Importer<Imports>,
        exporter: Exporter<Exports>,
        mapper: ExportMapper<Exports, Output>
    ): Invocable.Property<Imports, Output>

    public fun <Exports : Any, Output : Any> FunctionFactory.creating(
        identifier: Short,
        exporter: Exporter<Exports>,
        mapper: ExportMapper<Exports, Output>
    ): Invocable.Property<Unit, Output>

    public fun <Imports : Any> FunctionFactory.creating(
        identifier: Short,
        importer: Importer<Imports>,
    ): Invocable.Property<Imports, Unit>

    public fun FunctionFactory.creating(identifier: Short): Invocable.Property<Unit, Unit>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Imports : Any, Exports : Any, Output : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importer: Importer<Imports>,
    exporter: Exporter<Exports>,
    mapper: ExportMapper<Exports, Output>
): Invocable.Property<Imports, Output> = creating(
    identifier = identifier.identifier,
    importer = importer,
    exporter = exporter,
    mapper = mapper
)

public fun <Exports : Any, Output : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    exporter: Exporter<Exports>,
    mapper: ExportMapper<Exports, Output>
): Invocable.Property<Unit, Output> = creating(
    identifier = identifier.identifier,
    exporter = exporter,
    mapper = mapper
)

public fun <Imports : Any> FunctionFactory.creating(
    identifier: FunctionIdentifier,
    importer: Importer<Imports>,
): Invocable.Property<Imports, Unit> = creating(
    identifier = identifier.identifier,
    importer = importer
)

public fun FunctionFactory.creating(identifier: FunctionIdentifier): Invocable.Property<Unit, Unit> =
    creating(identifier = identifier.identifier)