package shuttle.client.function

import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.function.FunctionMetadata

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker
) : FunctionFactory,
    UnsafeCloseableScope() {

    private fun <Input : Any, Output : Any> creating(
        metadata: FunctionMetadata<Input, Output>,
        importer: FunctionImporter<Input>,
        exporter: FunctionExporter<Output>
    ): Invocable.Property<Input, Output> = notClosed {
        FunctionProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            identifier = metadata.identifier,
            importer = importer,
            exporter = exporter
        )
    }

    override fun <Input : Any, Output : Any> creating(
        metadata: FunctionMetadata<Input, Output>
    ): Invocable.Property<Input, Output> = creating(
        metadata = metadata,
        importer = EncodingFunctionImporter(metadata.inputCodec),
        exporter = DecodingFunctionExporter(metadata.outputCodec)
    )

    override fun <Output : Any> FunctionFactory.creating(
        metadata: FunctionMetadata<Unit, Output>
    ): Invocable.Property<Unit, Output> = creating(
        metadata = metadata,
        importer = UnitFunctionImporter,
        exporter = DecodingFunctionExporter(metadata.outputCodec)
    )

    override fun <Input : Any> FunctionFactory.creating(
        metadata: FunctionMetadata<Input, Unit>
    ): Invocable.Property<Input, Unit> = creating(
        metadata = metadata,
        importer = EncodingFunctionImporter(metadata.inputCodec),
        exporter = UnitFunctionExporter
    )

    override fun FunctionFactory.creating(
        metadata: FunctionMetadata<Unit, Unit>
    ): Invocable.Property<Unit, Unit> = creating(
        metadata = metadata,
        importer = UnitFunctionImporter,
        exporter = UnitFunctionExporter
    )
}