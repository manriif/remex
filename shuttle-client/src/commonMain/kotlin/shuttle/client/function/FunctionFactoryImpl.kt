package shuttle.client.function

import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.import.Importer
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.UnitExportMapper
import shuttle.client.invocable.UnitExportable
import shuttle.client.invocable.UnitImportable
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker
) : FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Imports : Any, Exports : Any, Output : Any> creating(
        identifier: Short,
        importer: Importer<Imports>,
        exporter: Exporter<Exports>,
        mapper: ExportMapper<Exports, Output>
    ) = notClosed({ "Factory is closed" }) {
        FunctionProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            identifier = identifier,
            importer = importer,
            exporter = exporter,
            mapper = mapper
        )
    }

    override fun <Exports : Any, Output : Any> FunctionFactory.creating(
        identifier: Short,
        exporter: Exporter<Exports>,
        mapper: ExportMapper<Exports, Output>
    ) = creating(
        identifier = identifier,
        importer = UnitImportable,
        exporter = exporter,
        mapper = mapper
    )

    override fun <Imports : Any> FunctionFactory.creating(
        identifier: Short,
        importer: Importer<Imports>
    ) = creating(
        identifier = identifier,
        importer = importer,
        exporter = UnitExportable,
        mapper = UnitExportMapper
    )

    override fun FunctionFactory.creating(identifier: Short) = creating(
        identifier = identifier,
        importer = UnitImportable,
        exporter = UnitExportable,
        mapper = UnitExportMapper
    )
}