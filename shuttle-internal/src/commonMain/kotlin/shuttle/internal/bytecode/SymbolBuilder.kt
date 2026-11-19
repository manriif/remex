package shuttle.internal.bytecode

internal class SymbolBuilder : Symbols.Builder {

    private val instructions = mutableMapOf<Int, MutableList<Symbol>>()
    private val constants = mutableListOf<Symbol>()
    private val locals = mutableListOf<Symbol>()

    override fun addInstruction(index: Int, symbol: Symbol) {
        instructions.getOrPut(index, ::mutableListOf) += symbol
    }

    override fun addConstant(symbol: Symbol) {
        constants += symbol
    }

    override fun addLocal(symbol: Symbol) {
        locals += symbol
    }

    override fun build(): Symbols = SymbolsImpl(
        instructions = instructions.toMap(),
        constants = constants.toList(),
        locals = locals.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal data class SymbolsImpl(
        private val instructions: Map<Int, List<Symbol>>,
        private val constants: List<Symbol>,
        private val locals: List<Symbol>
    ) : Symbols {

        override fun instruction(index: Int): List<Symbol> = instructions[index].orEmpty()

        override fun constant(index: Int): Symbol? = constants.getOrNull(index)

        override fun local(index: Int): Symbol? = locals.getOrNull(index)
    }
}
