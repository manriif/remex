package shuttle.client.imports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.ExportedInputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.ImportedInputArgument
import shuttle.client.exports.ExportMap
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvableImport<T>: Import.Resolvable<T> {

    fun createReference(name: String): Reference.Input<T>
}

internal class PullResolvableImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val parentName: String?
) : ResolvableImport<T> {

    override fun createReference(name: String) = ImportedInputArgument(
        pullMap = pullMap,
        property = property,
        resolver = resolver,
        name = this.parentName?.let { "${it}.${name}" } ?: name
    )
}

internal class ExportResolvableImport<T>(private val exportMap: ExportMap) : ResolvableImport<T> {

    override fun createReference(name: String) = ExportedInputArgument<T>(exportMap)
}

///////////////////////////////////////////////////////////////////////////
// Resolved
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvedImport<T> : Import.Resolved<T> {

    fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T>
}

internal class PullResolvedImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val parentName: String?,
    private val type: ValueType<T>
) : ResolvedImport<T> {

    override fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T> = pullMap.createVariable(
        compilation = compilation,
        name = this.parentName?.let { "${it}.${name}" } ?: name,
        type = type,
        resolver = resolver[property]
    )
}

internal class VariableResolvedImport<T> (private val variable: ReadableVariable<T>):
    ResolvedImport<T> {

    override fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T> = variable

    companion object {

        fun <T> from(
            type: ValueType<*>,
            variable: ReadableVariable<out Any?>
        ): VariableResolvedImport<T> {
            check(type == variable.type) {
                "Import type differs from variable type ($type vs ${variable.type})"
            }

            @Suppress("UNCHECKED_CAST")
            return VariableResolvedImport(variable as ReadableVariable<T>)
        }
    }
}