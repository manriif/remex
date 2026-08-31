package shuttle.client.import

import shuttle.client.compiler.variables.ImportedVariable
import kotlin.jvm.JvmInline
import kotlin.reflect.KProperty1

@JvmInline
internal value class PullMap<Input>(
    private val map: MutableMap<ImportedVariable<*>, Puller<Input, *>>
) {

    fun <T> register(
        variable: ImportedVariable<T>,
        property: KProperty1<Input, T>
    ) {
        check(map.put(variable, Puller(property, variable.type)) == null) {
            "A puller is already associated with the given variable"
        }
    }
}