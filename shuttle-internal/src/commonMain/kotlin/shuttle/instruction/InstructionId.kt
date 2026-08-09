package shuttle.instruction

internal enum class InstructionId(internal val id: Byte) {
    ProcedureCall(0),
    RegistryLoad(1),
    RegistryStore(2),
    ScopePush(3),
    ScopePop(4),
    VariablePush(5),
    VariableSelect(6),
    ValuePull(7),
    ValuePush(8),
}