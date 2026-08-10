package shuttle.instruction

internal enum class InstructionId(internal val id: Byte) {
    ProcedureCall(0),
    ScopePush(1),
    ScopePop(2),
    VariableDeclare(3),
    VariableLoad(4),
    VariableStore(5),
    VariablePull(6),
    VariablePush(7),
}