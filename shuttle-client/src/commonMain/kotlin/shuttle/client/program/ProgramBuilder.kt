@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api>