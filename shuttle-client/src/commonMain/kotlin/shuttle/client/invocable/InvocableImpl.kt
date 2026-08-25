package shuttle.client.invocable

import shuttle.client.program.Program

internal class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker,
    private val program: Program<Imports, Exports>
) : Invocable<Imports, Exports> {

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(program, imports)

    override fun toString(): String {
        TODO()
    }
}