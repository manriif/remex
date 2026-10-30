package shuttle.client.invocable

import shuttle.client.program.CompiledProgram

internal interface Invoker {

    operator fun <Input, Export, Output> invoke(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output>
}