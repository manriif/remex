package shuttle.client.function

import shuttle.client.invocable.Invoker
import shuttle.client.reference.ExportMapper
import shuttle.client.reference.ImportMapper
import shuttle.closeable.UnsafeCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class FunctionFactoryImpl(private val invoker: Invoker) :
    FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Import : Any, Input : Any, Output : Any, Export : Any> creating(
        identifier: FunctionIdentifier,
        importMapper: FunctionImportMapper<Import, Input>,
        exportMapper: FunctionExportMapper<Export, Output>,
        exportFactory: () -> Export
    ): ReadOnlyProperty<Any?, Function<Import, Input, Output, Export>> = notClosed {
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

internal val UnitFunctionImportMapper = ImportMapper<Unit, Unit, ImportMapper.Scope<Unit>> {}
internal val UnitFunctionExportMapper = ExportMapper<Unit, Unit, ExportMapper.Scope<Unit>> {}
internal val UnitFunctionExportFactory = {}