package shuttle.client.invocable

import shuttle.client.program.Program

internal interface Invoker {

    fun <Imports, Exports> execute(
        program: Program<Imports, Exports>,
        import: Imports
    ): Invocation<Exports>
}