package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.value.ValueType
import kotlin.collections.set

internal interface ExportResolver {

    fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class ResolvableExportResolver(private val pushMap: PushMap) : ExportResolver {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T> = pushMap.export(compilation, name, type)
}

internal class LocalExportResolver(
    private val exports: MutableMap<Export<*>, UninitializedVariable<*>>
) : ExportResolver {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T> {
        val export = NamedExport<T>(name)
        val variable = compilation.variables.createUninitialized(name, type)
        val resolver = VariableInstructionResolver.Store(variable)

        compilation.currentBlock.addInstruction(resolver)
        exports[export] = variable

        return export
    }
}