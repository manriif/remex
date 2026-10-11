package shuttle.bytecode

internal class SymbolBuilder : Symbols.Builder {

    private val constants = mutableListOf<String>()
    private val initializeds = mutableListOf<String>()
    private val uninitializeds = mutableListOf<String>()

    override fun addConstant(name: String) {
        constants.add(name)
    }

    override fun addInitialized(name: String) {
        initializeds.add(name)
    }

    override fun addUninitialized(name: String) {
        uninitializeds.add(name)
    }

    override fun build(): shuttle.bytecode.Symbols = Symbols(
        constants = constants.toList(),
        initializeds = initializeds.toList(),
        uninitializeds = uninitializeds.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal data class Symbols(
        private val constants: List<String>,
        private val initializeds: List<String>,
        private val uninitializeds: List<String>
    ) : shuttle.bytecode.Symbols {

        override fun constant(index: Int): String = constants[index]

        override fun initialized(index: Int): String = initializeds[index]

        override fun uninitialized(index: Int): String = uninitializeds[index]
    }
}