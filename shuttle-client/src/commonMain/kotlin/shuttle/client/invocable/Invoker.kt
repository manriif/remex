package shuttle.client.invocable

import shuttle.client.program.Program

internal interface Invoker {

    val debug: Boolean

    operator fun <Input, Export, Output> invoke(
        program: Lazy<Program<Input, Export, Output>>,
        input: Input
    ): Invocation<Output>
}