package shuttle.client.invocable

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.program.Program
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.client.program.compileProgram
import shuttle.instruction.FunctionScope

internal sealed class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker,
) : Invocable<Imports, Exports> {

    abstract val program: Program<Imports, Exports>

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(program, imports)

    override fun toString(): String {
        TODO()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    class OfFunction<Imports, Exports>(
        idGenerator: ProgramIdentifierGenerator,
        invoker: Invoker,
        name: String,
        val scope: FunctionScope,
        val identifier: Short,
        val importDescriptor: ImportDescriptor<Imports>,
        val exportDescriptor: ExportDescriptor<Exports>,
        exportFactory: () -> Exports
    ) : InvocableImpl<Imports, Exports>(invoker) {

        override val program: Program<Imports, Exports> by lazy {
            compileProgram(
                identifier = idGenerator.generate(),
                name = name,
                exportFactory = exportFactory
            ) {
                val invocable = this@OfFunction
                val imports by imports()
                var exports by exports()

                exports = invocable(imports)
            }
        }
    }

    class OfProgram<Imports, Exports>(
        invoker: Invoker,
        override val program: Program<Imports, Exports>
    ) : InvocableImpl<Imports, Exports>(invoker)
}