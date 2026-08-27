package shuttle.client.program

import shuttle.client.compiler.CompilationScope
import shuttle.client.function.HasFunctions

public interface ProgramBuilder<Functions, Imports> :
    CompilationScope<Imports>,
    HasFunctions<Functions>