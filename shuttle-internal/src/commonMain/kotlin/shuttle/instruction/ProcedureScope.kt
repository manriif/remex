package shuttle.instruction

public enum class ProcedureScope(internal val id: Byte) {
    None(-128),
    String(-127),
    Number(-126);

    public companion object {

        private val ProcedureScopes = ProcedureScope.entries.associateBy(ProcedureScope::id)

        public fun from(id: Byte): ProcedureScope = checkNotNull(ProcedureScopes[id]) {
            "Unknown procedure family: $id"
        }
    }
}