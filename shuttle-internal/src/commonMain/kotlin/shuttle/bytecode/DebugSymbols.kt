package shuttle.bytecode

public interface DebugSymbols {

    public fun constant(index: Int): String

    public fun initialized(index: Int): String

    public fun uninitialized(index: Int): String

    public fun import(index: Int): String

    public fun export(index: Int): String

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Collector {

        public fun addConstant(name: String)

        public fun addInitialized(name: String)

        public fun addUninitialized(name: String)

        public fun addImport(name: String)

        public fun addExport(name: String)

        public fun build(): DebugSymbols
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public fun builder(): Collector = DebugSymbolCollector()
    }
}