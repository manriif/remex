@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.exports.Export
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api> {

    public fun <T> Output<T>.Export(): Export<T>

    public fun <T, P : Primitive<T, P>> P.Export(): Export<T>
}