package shuttle.client.compiler.operation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.NumberConversionInstructionResolver
import shuttle.client.compiler.instruction.OperationInstructionResolver

internal object IncrementOperationSource : StackValueSource {

    override fun push(block: Block) {
        block.addInstruction(OperationInstructionResolver(Operation.Arithmetic.Inc))
    }
}

internal class SelfOperationSource(
    private val self: StackValueSource,
    private val operation: Operation
) : StackValueSource {

    override fun push(block: Block) {
        self.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class TwoPopOperationSource(
    private val lhs: StackValueSource,
    private val rhs: StackValueSource,
    private val operation: Operation
) : StackValueSource {

    override fun push(block: Block) {
        lhs.push(block)
        rhs.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class SelfConversionSource(
    private val self: StackValueSource,
    private val conversion: Conversion
) : StackValueSource {

    override fun push(block: Block) {
        self.push(block)
        block.addInstruction(NumberConversionInstructionResolver(conversion))
    }
}