package shuttle.client.invocable

import shuttle.client.program.Program

internal interface Invoker {

    val debug: Boolean

    fun <Imports, Exports, Output> execute(
        program: Lazy<Program<Imports, Exports, Output>>,
        import: Imports
    ): Invocation<Output>
}