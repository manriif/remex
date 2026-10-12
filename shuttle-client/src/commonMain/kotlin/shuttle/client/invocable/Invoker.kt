package shuttle.client.invocable

import shuttle.client.program.CompiledProgram

internal interface Invoker {

    val debug: Boolean

    operator fun <Input, Export, Output> invoke(
        program: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output>
}