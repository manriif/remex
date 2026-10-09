package shuttle.client.exports

import shuttle.client.compiler.reference.Reference
import kotlin.reflect.KProperty1

internal class ExportMap<Input>(
    private val propertyReferences: Map<KProperty1<Input, *>, Reference.Primitive<*, *>>
) {

    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(property: KProperty1<Input, T>): Reference.Primitive<T, *> {
        val reference = checkNotNull(propertyReferences[property]) {
            "No variable found for ${property.name}"
        }

        return reference as Reference.Primitive<T, *>
    }
}