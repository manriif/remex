package shuttle.client.exports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference
import kotlin.reflect.KProperty1

internal class ExportInterceptor<R>(
    private val exports: Map<KProperty1<R, Reference.Primitive<*, *>>, ExportEntry<R, *>>
) : ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        exports.forEach { (key, entry) ->
            key.get(value).impl.source.push(block)
            entry.variable.store(block)
        }
    }
}