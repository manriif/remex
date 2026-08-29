package shuttle.bytecode

internal class DebugSymbolCollector : DebugSymbols.Collector {

    private val constants = mutableListOf<String>()
    private val locals = mutableListOf<String>()
    private val imports = mutableListOf<String>()
    private val exports = mutableListOf<String>()

    override fun addConstant(name: String) {
        constants.add(name)
    }

    override fun addLocal(name: String) {
        locals.add(name)
    }

    override fun addImport(name: String) {
        imports.add(name)
    }

    override fun addExport(name: String) {
        exports.add(name)
    }

    override fun build(): DebugSymbols = Symbols(
        constants = constants.toList(),
        locals = locals.toList(),
        imports = imports.toList(),
        exports = exports.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal class Symbols(
        private val constants: List<String>,
        private val locals: List<String>,
        private val imports: List<String>,
        private val exports: List<String>
    ) : DebugSymbols {

        override fun constant(index: Int): String = constants[index]

        override fun local(index: Int): String = locals[index]

        override fun import(index: Int): String = imports[index]

        override fun export(index: Int): String = exports[index]
    }
}