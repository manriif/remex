package shuttle.bytecode

internal class DebugSymbolCollector : DebugSymbols.Collector {

    private val constants = mutableListOf<String>()
    private val initializeds = mutableListOf<String>()
    private val uninitializeds = mutableListOf<String>()
    private val imports = mutableListOf<String>()
    private val exports = mutableListOf<String>()

    override fun addConstant(name: String) {
        constants.add(name)
    }

    override fun addInitialized(name: String) {
        initializeds.add(name)
    }

    override fun addUninitialized(name: String) {
        uninitializeds.add(name)
    }

    override fun addImport(name: String) {
        imports.add(name)
    }

    override fun addExport(name: String) {
        exports.add(name)
    }

    override fun build(): DebugSymbols = Symbols(
        constants = constants.toList(),
        initializeds = initializeds.toList(),
        uninitializeds = uninitializeds.toList(),
        imports = imports.toList(),
        exports = exports.toList()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Impl
    ///////////////////////////////////////////////////////////////////////////

    internal data class Symbols(
        private val constants: List<String>,
        private val initializeds: List<String>,
        private val uninitializeds: List<String>,
        private val imports: List<String>,
        private val exports: List<String>
    ) : DebugSymbols {

        override fun constant(index: Int): String = constants[index]

        override fun initialized(index: Int): String = initializeds[index]

        override fun uninitialized(index: Int): String = uninitializeds[index]

        override fun import(index: Int): String = imports[index]

        override fun export(index: Int): String = exports[index]
    }
}