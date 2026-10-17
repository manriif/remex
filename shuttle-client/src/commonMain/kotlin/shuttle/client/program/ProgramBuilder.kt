@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.dsl.BlockScope
import shuttle.client.environment.HasEnvironment

public interface ProgramBuilder<Export, Environment> :
    BlockScope<Export>,
    HasEnvironment<Environment>