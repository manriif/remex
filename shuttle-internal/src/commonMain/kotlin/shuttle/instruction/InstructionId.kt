package shuttle.instruction

internal enum class InstructionId(internal val id: Byte) {
    Abort(0),
    Call(1),
    JumpIfFalse(2),
    JumpIfTrue(3),
    Jump(4),
    //FramePush(5),
    //FramePop(6),
    ConstantPush(7),
    ConstantPop(8),
    LocalPush(9),
    LocalPop(10),
    LocalImport(11),
    LocalExport(12)
}