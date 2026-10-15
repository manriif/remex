package shuttle.client.compiler.block

import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import kotlin.reflect.KProperty1

internal class ReturnInterceptor<R>(
    private val exports: Map<KProperty1<R, Reference<*>>, LocalVariable<*>>
) {

    fun intercept(block: Block<R>, value: R) {
        exports.forEach { (key, entry) ->
            key.get(value).referenceImpl.operand.emit(block)
            entry.store(block)
        }
    }
}