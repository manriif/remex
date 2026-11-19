package shuttle.internal.bytecode

public interface Symbols {

    // The labels placed at the instruction index, empty when there is none.
    public fun instruction(index: Int): List<Symbol>

    public fun constant(index: Int): Symbol?

    public fun local(index: Int): Symbol?

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    public interface Builder {

        public fun addInstruction(index: Int, symbol: Symbol)

        public fun addConstant(symbol: Symbol)

        public fun addLocal(symbol: Symbol)

        public fun build(): Symbols
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public fun builder(): Builder = SymbolBuilder()
    }
}
