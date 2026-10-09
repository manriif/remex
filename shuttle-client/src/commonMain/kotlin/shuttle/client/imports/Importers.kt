package shuttle.client.imports

import shuttle.client.compiler.reference.ExportedInputReference
import shuttle.client.compiler.reference.ImportedInputReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.variable.PullSource
import shuttle.client.exports.ExportMap
import kotlin.reflect.KProperty1

internal interface Importer<Input> {

    //fun <T> import(property: KProperty1<Input, T>): Reference.Input<T>

    fun <T, P : Primitive<T, P>> import(property: PrimitiveProperty<Input, T, P>): P
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PullImporter<Parent, Input>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>
) : Importer<Input> {

    /*override fun <T> import(property: KProperty1<Input, T>) = ImportedInputReference(
        pullMap = pullMap,
        resolver = resolver,
        property = property
    )*/

    override fun <T, P : Primitive<T, P>> import(property: PrimitiveProperty<Input, T, P>): P =
        property.metadata.factory(
            PullSource(
                pullMap = pullMap,
                name = property.property.name,
                type = property.metadata.type,
                resolver = resolver[property.property]
            )
        )
}

internal class ExportImporter<Input>(
    private val propertyReferences: Map<KProperty1<Input, *>, Primitive<*, *>>
) : Importer<Input> {

    /*override fun <T> import(property: KProperty1<Input, T>): Reference.Input<T> =
        ExportedInputReference(exportMap)*/

    override fun <T, P : Primitive<T, P>> import(property: PrimitiveProperty<Input, T, P>): P {

    }
}

internal class PrimitiveImporter<Input>(private val reference: Primitive<*, *>) : Importer<Input> {

    /*override fun <T> import(property: KProperty1<Input, T>): Reference.Input<T> =
        error("Unexpected input import from variable")*/

    @Suppress("UNCHECKED_CAST")
    override fun <T, P : Primitive<T, P>> import(property: PrimitiveProperty<Input, T, P>): P =
        reference as P
}