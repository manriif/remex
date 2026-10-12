package shuttle.client.adapter

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import kotlin.reflect.KProperty1

internal class ExportInterceptor<R>(
    private val exports: Map<KProperty1<R, PrimitiveReference<*, *>>, ExportEntry<R, *>>
) : ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        exports.forEach { (key, entry) ->
            key.get(value).impl.operand.emit(block)
            entry.variable.store(block)
        }
    }
}