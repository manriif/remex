package shuttle.bytecode

public interface Symbols {

    public fun constant(index: Int): String

    public fun initialized(index: Int): String

    public fun uninitialized(index: Int): String

    public fun imported(index: Int): String

    public fun exported(index: Int): String

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Builder {

        public fun addConstant(name: String)

        public fun addInitialized(name: String)

        public fun addUninitialized(name: String)

        public fun addImported(name: String)

        public fun addExported(name: String)

        public fun build(): Symbols
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public fun builder(): Builder = SymbolBuilder()
    }
}