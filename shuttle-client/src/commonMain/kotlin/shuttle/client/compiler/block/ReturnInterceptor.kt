package shuttle.client.compiler.block

import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.ExportField

internal class ReturnInterceptor<R>(private val exports: List<ExportField<R>>) {

    fun intercept(block: Block<R>, value: R) {
        exports.forEach { export ->
            (export.getter.get(value) as Reference).referenceImpl.operand.emit(block)
            export.variable.store(block)
        }
    }
}