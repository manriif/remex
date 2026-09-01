package shuttle.instruction

internal enum class InstructionId {
    Abort,
    Return,
    CallBuiltinFunction,
    CallProxyFunction,
    JumpIfFalse,
    JumpIfTrue,
    Jump,
    ConstantLoad,
    InitializedLoad,
    InitializedStore,
    UninitializedLoad,
    UninitializedStore,
    ImportLoad,
    ImportPull,
    ExportStore,
    ExportPush
}