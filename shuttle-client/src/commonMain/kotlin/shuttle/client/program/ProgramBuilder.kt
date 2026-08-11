package shuttle.client.program

import shuttle.client.function.HasFunctions

public interface ProgramBuilder<Functions, Imports, Exports> :
    FrameScope<Imports, Exports>,
    HasFunctions<Functions> {

    ///////////////////////////////////////////////////////////////////////////
    // VM
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Terminates the VM.
     */
    public fun exit(): Nothing
}