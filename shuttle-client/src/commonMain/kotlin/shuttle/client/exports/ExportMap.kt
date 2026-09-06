package shuttle.client.exports

import shuttle.client.compiler.references.ReadableVariable
import kotlin.jvm.JvmInline

@JvmInline
internal value class ExportMap(private val exports: Map<String, ReadableVariable<*>>) {

    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(propertyName: String): ReadableVariable<T> {
        val variable = checkNotNull(exports[propertyName]) {
            "No variable found for $propertyName"
        }

        return variable as ReadableVariable<T>
    }
}