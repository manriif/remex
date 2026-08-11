package shuttle.client.function

import shuttle.client.invocable.Invoker
import shuttle.closeable.UnsafeCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class FunctionFactoryImpl(private val invoker: Invoker) :
    FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        identifier: FunctionIdentifier,
        importDescriptor: ImportDescriptor<Imports>,
        exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<Any?, Function<Imports, Exports>> = notClosed {
        FunctionProperty(
            invoker = invoker,
            identifier = identifier,
            importDescriptor = importDescriptor,
            exportDescriptor = exportDescriptor,
            exportFactory = exportFactory
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitImportDescriptor: ImportDescriptor<Unit> = {}
internal val UnitExportDescriptor: ExportDescriptor<Unit> = {}