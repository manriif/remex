@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockScope

public interface Loop : BlockScope {

    public fun Break(): Nothing

    public fun Continue(): Nothing
}