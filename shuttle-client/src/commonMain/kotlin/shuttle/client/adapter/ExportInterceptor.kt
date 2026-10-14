package shuttle.client.adapter

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import kotlin.reflect.KProperty1

internal class ExportInterceptor<R>(
    private val exports: Map<KProperty1<R, Reference<*>>, LocalVariable<*>>
) : ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        exports.forEach { (key, entry) ->
            key.get(value).referenceImpl.operand.emit(block)
            entry.store(block)
        }
    }
}