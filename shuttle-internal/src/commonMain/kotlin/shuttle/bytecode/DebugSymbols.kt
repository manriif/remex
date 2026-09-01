package shuttle.bytecode

public interface DebugSymbols {

    public fun constant(index: Int): String

    public fun initialized(index: Int): String

    public fun uninitialized(index: Int): String

    public fun imported(index: Int): String

    public fun exported(index: Int): String

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Collector {

        public fun addConstant(name: String)

        public fun addInitialized(name: String)

        public fun addUninitialized(name: String)

        public fun addImported(name: String)

        public fun addExported(name: String)

        public fun build(): DebugSymbols
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public fun collector(): Collector = DebugSymbolCollector()
    }
}