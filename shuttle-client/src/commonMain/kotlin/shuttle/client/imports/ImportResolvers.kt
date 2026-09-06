package shuttle.client.imports

import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.exports.ExportMap
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal interface ImportResolver<Input> {

    fun <T> import(property: KProperty1<Input, T>): ResolvableImport<T>

    fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PullImportResolver<Parent, Input>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val name: String? = null
) : ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>) = PullResolvableImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        parentName = name
    )

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T> = PullResolvedImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        parentName = name,
        type = type,
    )
}

internal class ExportImportResolver<Input>(private val exportMap: ExportMap) :
    ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>): ResolvableImport<T> =
        ExportResolvableImport(exportMap)

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T> = VariableResolvedImport.from(type, exportMap[property.name])
}

internal class VariableImportResolver<Input>(private val variable: ReadableVariable<Input>) :
    ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>): ResolvableImport<T> {
        error("Unexpected import from variable")
    }

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T> = VariableResolvedImport.from(type, variable)
}