package shuttle.bytecode

internal class SymbolBuilder : Symbols.Builder {

    private val constants = mutableListOf<String>()
    private val locals = mutableListOf<String>()

    override fun addConstant(name: String) {
        constants.add(name)
    }

    override fun addLocal(name: String) {
        locals.add(name)
    }

    override fun build(): Symbols = SymbolsImpl(
        constants = constants.toList(),
        locals = locals.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal data class SymbolsImpl(
        private val constants: List<String>,
        private val locals: List<String>
    ) : Symbols {

        override fun constant(index: Int): String = constants[index]

        override fun local(index: Int): String = locals[index]
    }
}