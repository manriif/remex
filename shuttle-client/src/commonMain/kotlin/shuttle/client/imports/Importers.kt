package shuttle.client.imports

import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ExportedInputArgument
import shuttle.client.compiler.references.ImportedInputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.exports.ExportMap
import shuttle.descriptor.TypedProperty
import kotlin.reflect.KProperty1

internal interface Importer<Input> {

    fun <T> import(property: KProperty1<Input, T>): ArgumentReference<T>

    fun <T> import(property: TypedProperty<Input, T>): ImportBase<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PullImporter<Parent, Input>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>
) : Importer<Input> {

    override fun <T> import(property: KProperty1<Input, T>) = ImportedInputArgument(
        pullMap = pullMap,
        resolver = resolver,
        property = property
    )

    override fun <T> import(property: TypedProperty<Input, T>) = PullImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property
    )
}

internal class ExportImporter<Input>(private val exportMap: ExportMap) :
    Importer<Input> {

    override fun <T> import(property: KProperty1<Input, T>) =
        ExportedInputArgument<T>(exportMap.nested(property.name))

    override fun <T> import(property: TypedProperty<Input, T>) =
        VariableImport.from<T>(property.type, exportMap[property.property])
}

internal class VariableImporter<Input>(private val variable: ReadableVariable<Input>) :
    Importer<Input> {

    override fun <T> import(property: KProperty1<Input, T>): ArgumentReference<T> =
        error("Unexpected input import from variable")

    override fun <T> import(property: TypedProperty<Input, T>) =
        VariableImport.from<T>(property.type, variable)
}