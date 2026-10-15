package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.PullOperand
import shuttle.instruction.OpenStreamInstruction

internal sealed interface ImportSource {

    fun pull(field: LocalVariable<*>): Operand

    fun open(stream: Short): Operand
}

internal object RootImportSource : ImportSource {

    override fun pull(field: LocalVariable<*>): Operand = PullOperand(field)

    override fun open(stream: Short): Operand = OpenStreamInstruction(stream).toOperand()
}

internal class ElementImportSource(private val iteration: StreamIteration) : ImportSource {

    override fun pull(field: LocalVariable<*>): Operand = StreamPullOperand(iteration, field)

    override fun open(stream: Short): Operand = OpenNestedStreamOperand(iteration, stream)
}
