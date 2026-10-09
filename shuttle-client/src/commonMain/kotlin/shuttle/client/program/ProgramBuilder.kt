@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.exports.Export
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api> {

    ///////////////////////////////////////////////////////////////////////////
    // Exports
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Export(reference: Output<T>): Export<T>

    public fun <T, P : Primitive<T, P>> Export(reference: P): Export<T>
}