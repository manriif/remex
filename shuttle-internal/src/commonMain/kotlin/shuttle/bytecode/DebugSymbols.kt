package shuttle.bytecode

public interface DebugSymbols {

    public fun constant(index: Int): String

    public fun local(index: Int): String

    public fun import(index: Int): String

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Builder {

        public fun addConstant(name: String)

        public fun addLocal(name: String)

        public fun addImport(name: String)

        public fun build(): DebugSymbols
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public fun builder(): Builder = DebugSymbolBuilder()
    }
}