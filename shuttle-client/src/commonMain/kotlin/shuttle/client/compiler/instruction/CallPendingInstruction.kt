package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.CallInstruction

internal class CallPendingInstruction(
    private val namespace: Short,
    private val identifier: Short
) : PendingInstruction {

    override fun BlockMarkerResolver.resolve() = CallInstruction(namespace, identifier)
}