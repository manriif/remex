@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.exports.Export
import shuttle.client.imports.Import
import shuttle.client.proxy.HasProxyApi
import kotlin.reflect.KProperty

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api> {

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Exportable<T>.export(): Export<T>
}