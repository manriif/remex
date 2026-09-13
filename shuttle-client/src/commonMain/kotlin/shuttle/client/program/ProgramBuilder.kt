@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.references.Reference.Evaluated
import shuttle.client.exports.Export
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api> {

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Evaluated<T>.export(): Export<T>
}