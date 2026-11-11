package shuttle.client.invocable

import shuttle.client.program.CompiledProgram

internal interface Invoker {

    fun generateIdentifier(): Short

    // Runs the program in the calling coroutine.
    suspend operator fun <Input, Export, Output> invoke(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Output

    fun <Input, Export, Output> call(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Call<Output>
}