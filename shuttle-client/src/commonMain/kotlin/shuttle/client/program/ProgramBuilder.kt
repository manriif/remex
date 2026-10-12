@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.dsl.BlockScope
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Export, Api> :
    BlockScope<Export>,
    HasProxyApi<Api>