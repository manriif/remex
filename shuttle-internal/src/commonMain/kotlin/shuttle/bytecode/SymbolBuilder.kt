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

    override fun build(): shuttle.bytecode.Symbols = Symbols(
        constants = constants.toList(),
        locals = locals.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal data class Symbols(
        private val constants: List<String>,
        private val locals: List<String>
    ) : shuttle.bytecode.Symbols {

        override fun constant(index: Int): String = constants[index]

        override fun local(index: Int): String = locals[index]
    }
}