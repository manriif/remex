package shuttle.bytecode

internal class DebugSymbolBuilder : DebugSymbols.Builder {

    private val constants = mutableListOf<String>()
    private val locals = mutableListOf<String>()
    private val imports = mutableListOf<String>()

    override fun addConstant(name: String) {
        constants.add(name)
    }

    override fun addLocal(name: String) {
        locals.add(name)
    }

    override fun addImport(name: String) {
        imports.add(name)
    }

    override fun build(): DebugSymbols = Symbols(
        constants = constants.toList(),
        locals = locals.toList(),
        imports = imports.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal class Symbols(
        private val constants: List<String>,
        private val locals: List<String>,
        private val imports: List<String>
    ) : DebugSymbols {

        override fun constant(index: Int): String = constants[index]

        override fun local(index: Int): String = locals[index]

        override fun import(index: Int): String = imports[index]
    }
}