package shuttle.client.program

import shuttle.client.function.HasFunctions

public interface ProgramBuilder<Functions, Import, Input, Output, Export> :
    BodyScope<Import, Export>,
    HasFunctions<Functions> {

    public val input: Input
    public val output: Output
}