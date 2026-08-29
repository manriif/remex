package shuttle.client.compiler

import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableContainer
import shuttle.client.compiler.references.variableSymbolName
import shuttle.client.external.ImportResolver
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value

internal open class ChildCompilation<Imports>(
    override val name: String,
    private val parent: Compilation<Imports>,
    private val uninitializedVariables: MutableList<Variable.Loadable<Imports, *>>
) : Compilation<Imports>,
    UnsafeCloseableScope() {

    override val variables: VariableContainer<Imports> = Variables()

    override val currentBlock: Block
        get() = notClosed { parent.currentBlock }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inner class Variables : VariableContainer<Imports> {

        private inline fun <V : Variable<*, *>> prefix(
            baseName: String,
            compute: (prefixedName: String) -> V,
        ): V = notClosed {
            compute("${name}.$baseName")
        }

        override fun <T> create(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<Imports, T> = prefix(name) { prefixedName ->
            parent.variables.create(prefixedName, initialValue)
        }

        override fun <T> create(
            name: String,
            resolver: ImportResolver<Imports, T>
        ): ImportedVariable<Imports, T> = prefix(name) { prefixedName ->
            parent.variables.create(prefixedName, resolver)
        }

        override fun <T> create(
            name: String,
            ref: Reference.Exportable<Imports, T>
        ): Variable.Storable<Imports, T> = prefix(name) { prefixedName ->
            val name = variableSymbolName(
                compilationName = this@ChildCompilation.name,
                blockName = currentBlock.name,
                name = prefixedName
            )

            val variable = parent.variables.create("name")

            storableVariables.add()
        }
    }
}