package shuttle.client.export

import shuttle.client.compiler.variables.ExportedVariable
import kotlin.jvm.JvmInline

@JvmInline
internal value class PushMap(private val map: MutableMap<ExportedVariable<*>, Pusher<*>>) {

    fun <T> register(variable: ExportedVariable<T>) {
        check(map.put(variable, Pusher(variable.marker, variable.type)) == null) {
            "A pusher is already associated with the given variable"
        }
    }
}