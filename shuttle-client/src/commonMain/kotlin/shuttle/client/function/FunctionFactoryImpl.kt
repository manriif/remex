package shuttle.client.function

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.FunctionScope
import kotlin.properties.ReadOnlyProperty

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val scope: FunctionScope
) : FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        identifier: Short,
        importDescriptor: ImportDescriptor<Imports>,
        exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>> = notClosed {
        FunctionProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            scope = scope,
            identifier = identifier,
            importDescriptor = importDescriptor,
            exportDescriptor = exportDescriptor,
            exportFactory = exportFactory
        )
    }
}