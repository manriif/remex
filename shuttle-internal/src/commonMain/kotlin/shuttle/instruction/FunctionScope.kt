package shuttle.instruction

public enum class FunctionScope(internal val id: Byte) {
    External(-128),
    String(-127),
    Number(-126);

    public companion object {

        private val FunctionScopes = FunctionScope.entries.associateBy(FunctionScope::id)

        public fun from(id: Byte): FunctionScope = checkNotNull(FunctionScopes[id]) {
            "Unknown procedure scope: $id"
        }
    }
}