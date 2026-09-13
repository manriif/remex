package shuttle.client.exports

import shuttle.client.compiler.reference.ReadableVariable
import kotlin.reflect.KProperty1

internal class ExportMap(private val variables: Map<String, ReadableVariable<*>>) {

    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(property: KProperty1<*, T>): ReadableVariable<T> {
        val variable = checkNotNull(variables[property.name]) {
            "No variable found for ${property.name}"
        }

        return variable as ReadableVariable<T>
    }
}