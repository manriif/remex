package shuttle.client.function

import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.function.FunctionConfiguration

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val builtin: Boolean
) : FunctionFactory,
    UnsafeCloseableScope() {

    private fun <Input : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>,
        exportMapper: FunctionExportMapper<Output>
    ): Invocable.Property<Input, Output> = notClosed {
        FunctionProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            builtin = builtin,
            identifier = configurator.identifier,
            inputDescriptor = configurator.inputDescriptor,
            outputDescriptor = configurator.outputDescriptor,
            exportMapper = exportMapper
        )
    }

    override fun <Input : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>
    ): Invocable.Property<Input, Output> = creating(
        configurator = configurator,
        exportMapper = DecodingFunctionExportAdapter(configurator.outputCodec)
    )

    override fun <Output : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Output>
    ): Invocable.Property<Unit, Output> = creating(
        configurator = configurator,
        exportMapper = DecodingFunctionExportAdapter(configurator.outputCodec)
    )

    override fun <Input : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Input, Unit>
    ): Invocable.Property<Input, Unit> = creating(
        configurator = configurator,
        exportMapper = UnitFunctionExporter
    )

    override fun FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit> = creating(
        configurator = configurator,
        exportMapper = UnitFunctionExporter
    )
}