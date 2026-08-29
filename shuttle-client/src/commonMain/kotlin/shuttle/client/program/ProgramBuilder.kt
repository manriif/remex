package shuttle.client.program

import shuttle.client.compiler.CompilationScope
import shuttle.client.external.Instantiator
import shuttle.client.function.HasFunctions

public interface ProgramBuilder<Functions, Imports> :
    CompilationScope<Imports>,
    HasFunctions<Functions> {

    public interface Exporting<Function, Imports, Exports> : ProgramBuilder<Function, Imports> {

        public fun export(
            block: ProgramExport.Scope<Imports>.() -> Instantiator<Exports>
        ): ProgramExport<Exports>
    }
}