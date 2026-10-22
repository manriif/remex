package shuttle.instruction

import shuttle.bytecode.Symbols

public sealed class RuntimeInstruction : Instruction()

/**
 * Pops an Int exit code and aborts the program.
 */
public data object AbortRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Abort

    override fun toString(symbols: Symbols?): String =
        format("Abort the program")

    internal object Codec : SelfInstructionCodec<AbortRuntimeInstruction>(AbortRuntimeInstruction)
}

/**
 * Throws when the top value is null. The value stays on the stack.
 */
public data object RequireNotNullRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = RequireNotNull

    override fun toString(symbols: Symbols?): String =
        format("Require a non-null value")

    internal object Codec :
        SelfInstructionCodec<RequireNotNullRuntimeInstruction>(RequireNotNullRuntimeInstruction)
}

/**
 * Pops a String and emits it to the echoes of the invocation, in program order.
 */
public data object EchoRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Echo

    override fun toString(symbols: Symbols?): String =
        format("Echo the message")

    internal object Codec : SelfInstructionCodec<EchoRuntimeInstruction>(EchoRuntimeInstruction)
}
