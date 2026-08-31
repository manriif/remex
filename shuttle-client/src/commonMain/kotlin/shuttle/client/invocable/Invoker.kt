package shuttle.client.invocable

import shuttle.client.program.Program

internal interface Invoker {

    val debug: Boolean

    fun <Input, Import, Export, Output> execute(
        program: Lazy<Program<Input, Import, Export, Output>>,
        input: Input
    ): Invocation<Output>
}