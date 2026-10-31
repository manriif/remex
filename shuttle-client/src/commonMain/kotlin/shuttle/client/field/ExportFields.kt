package shuttle.client.field

import shuttle.adapter.ExportDescriptor
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.fault.CatchableImpl
import shuttle.instruction.PullExceptionInstruction
import shuttle.primitive.Primitive
import shuttle.toShortChecking
import shuttle.value.ValueType

// Receives each exported field and gives the operand that reads it.
internal fun interface ExportFields<Root> {

    fun add(path: String, valueType: ValueType<*>, getter: FieldGetter<Root, Primitive>): Operand

    companion object {

        // Into new locals, which the invocable writes before returning.
        fun <Root> locals(
            registry: VariableRegistry,
            exports: MutableList<ExportField<Root>>
        ) = ExportFields { path, valueType, getter ->
            registry.createLocal(path, valueType, temporary = true).also { variable ->
                exports += ExportField(getter, variable)
            }
        }
    }
}

// Each field reads its leaf from the throwable when used, as this fault.
internal fun <T> CatchableImpl<*, T>.pulledFrom(throwable: Operand): T {
    var field = 0

    val fields = ExportFields<T> { _, _, _ ->
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(namespace, identifier, index))
        }
    }

    return ExporterImpl(FieldGetter.self(), fields).use { scope ->
        exportDescriptor.run { scope.describe() }
    }
}

// The getters of the exported fields, in export order, without creating locals.
internal fun <T> ExportDescriptor<T>.fieldGetters(): List<FieldGetter<T, Primitive>> = buildList {
    val fields = ExportFields { _, _, getter ->
        add(getter)
        Operand { error("Listed fields have no value") }
    }

    ExporterImpl(FieldGetter.self(), fields).use { scope ->
        val _ = scope.describe()
    }
}