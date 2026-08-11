package shuttle.client.function

import shuttle.client.invocable.Invoker
import shuttle.closeable.UnsafeCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class FunctionFactoryImpl(private val invoker: Invoker) :
    FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> creating(
        identifier: FunctionIdentifier,
        importMapper: FunctionImportMapper<Imports, Inputs>,
        exportMapper: FunctionExportMapper<Exports, Outputs>,
        exportFactory: () -> Exports
    ): ReadOnlyProperty<Any?, Function<Imports, Inputs, Outputs, Exports>> = notClosed {
        FunctionProperty(
            invoker = invoker,
            identifier = identifier,
            importMapper = importMapper,
            exportMapper = exportMapper,
            exportFactory = exportFactory
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitFunctionImportMapper: FunctionImportMapper<Unit, Unit> = {}
internal val UnitFunctionExportMapper: FunctionExportMapper<Unit, Unit> = {}
internal val UnitFunctionExportFactory = {}