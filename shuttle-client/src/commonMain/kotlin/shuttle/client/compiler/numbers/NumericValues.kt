package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.NumberConversionInstructionResolver
import shuttle.client.compiler.instructions.OperationInstructionResolver
import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal class SelfNumericOperationValue(
    private val self: StackValue,
    private val operation: Operation
): StackValue {

    override fun push(block: Block) {
        self.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class TwoPopNumericOperationValue(
    private val lhs: StackValue,
    private val rhs: StackValue,
    private val operation: Operation
): StackValue {

    override fun push(block: Block) {
        lhs.push(block)
        rhs.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class ConversionNumericOperationValue(
    private val self: StackValue,
    private val conversion: NumberConversion
): StackValue {

    override fun push(block: Block) {
        self.push(block)
        block.addInstruction(NumberConversionInstructionResolver(conversion))
    }
}