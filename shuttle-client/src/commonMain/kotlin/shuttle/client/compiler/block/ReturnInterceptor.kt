package shuttle.client.compiler.block

import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.ExportField

// Emits what a Return does before it jumps to the return label.
internal fun interface ReturnInterceptor<R> {

    fun intercept(block: Block<R>, value: R)
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

// Stores the exported fields of the returned value into their locals.
internal class ExportInterceptor<R>(private val exports: List<ExportField<R>>) :
    ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        exports.forEach { export ->
            export.getter.get(value).emitLeaf(block)
            export.variable.store(block)
        }
    }
}

// Stores every returned value into one local, typed by the first Return.
internal class ResultInterceptor<T : OptionalReference<*>> : ReturnInterceptor<T> {

    var variable: LocalVariable<*>? = null
        private set

    // The first returned value, as a reference and as it was returned.
    var result: ReferenceInternal<T>? = null
        private set

    var first: T? = null
        private set

    override fun intercept(block: Block<T>, value: T) {
        val reference = value.referenceImpl

        val variable = variable ?: block.variables
            .createLocal("async", reference.valueType, temporary = true)
            .also {
                variable = it
                result = reference
                first = value
            }

        reference.operand.emit(block)
        variable.store(block)
    }
}

// Return takes Nothing in a Launch or a Produce body, so it can never be called.
internal object NothingInterceptor : ReturnInterceptor<Nothing> {

    override fun intercept(block: Block<Nothing>, value: Nothing): Unit = value
}
