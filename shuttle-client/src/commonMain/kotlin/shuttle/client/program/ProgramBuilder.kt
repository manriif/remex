package shuttle.client.program

import shuttle.client.function.HasFunctions

public interface ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports> :
    BodyScope<Imports, Exports>,
    HasFunctions<Functions> {

    public val inputs: Inputs
    public val outputs: Outputs
}