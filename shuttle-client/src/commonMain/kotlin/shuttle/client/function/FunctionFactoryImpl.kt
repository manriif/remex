package shuttle.client.function

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.ProcedureScope
import kotlin.properties.ReadOnlyProperty

internal class FunctionFactoryImpl(
    private val invoker: Invoker,
    private val scope: ProcedureScope,
) : FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        identifier: Short,
        importDescriptor: ImportDescriptor<Imports>,
        exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>> = notClosed {
        FunctionProperty(
            invoker = invoker,
            scope = scope,
            identifier = identifier,
            importDescriptor = importDescriptor,
            exportDescriptor = exportDescriptor,
            exportFactory = exportFactory
        )
    }
}