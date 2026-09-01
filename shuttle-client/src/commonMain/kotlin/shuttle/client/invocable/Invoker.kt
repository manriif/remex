package shuttle.client.invocable

import shuttle.client.program.Program

internal interface Invoker {

    val debug: Boolean

    fun <Input, Export, Output> execute(
        program: Lazy<Program<Input, Export, Output>>,
        input: Input
    ): Invocation<Output>
}