package shuttle.client.exports

import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.variable.ReadableVariable
import kotlin.reflect.KProperty1

internal class ExportMap(private val variables: Map<String, Reference.Primitive<*>>) {

    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(property: KProperty1<*, T>): Reference.Primitive<P> {
        val variable = checkNotNull(variables[property.name]) {
            "No variable found for ${property.name}"
        }

        return variable as ReadableVariable<T>
    }
}