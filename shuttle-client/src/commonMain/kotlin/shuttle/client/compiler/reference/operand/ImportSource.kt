package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.PullOperand
import shuttle.instruction.ImportStreamInstruction

internal sealed interface ImportSource {

    fun pull(field: LocalVariable<*>): Operand

    fun handle(stream: Short): Operand
}

internal object RootImportSource : ImportSource {

    override fun pull(field: LocalVariable<*>): Operand = PullOperand(field)

    override fun handle(stream: Short): Operand = ImportStreamInstruction(stream).toOperand()
}

internal class ElementImportSource(private val iteration: StreamIteration) : ImportSource {

    override fun pull(field: LocalVariable<*>): Operand = StreamPullOperand(iteration, field.index)

    override fun handle(stream: Short): Operand = ImportNestedStreamOperand(iteration, stream)
}
