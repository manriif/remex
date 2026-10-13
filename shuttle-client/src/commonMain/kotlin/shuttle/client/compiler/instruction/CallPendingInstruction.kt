package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.instruction.CallInstruction

internal class CallPendingInstruction(
    private val namespace: Short,
    private val identifier: Short
) : PendingInstruction {

    override fun BlockLabelResolver.resolve() = CallInstruction(namespace, identifier)
}