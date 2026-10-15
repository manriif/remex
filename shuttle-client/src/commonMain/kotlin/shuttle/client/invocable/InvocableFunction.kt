package shuttle.client.invocable

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.ImportAdapterDescriptorScope
import shuttle.client.adapter.ImportProperty
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.instruction.CallInstruction

internal class InvocableFunction<Input, Import, Export : Any, Output>(
    invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    name: String,
    private val namespace: Short,
    private val identifier: Short,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    idGenerator = idGenerator,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    val importProperties: List<ImportProperty<Import>> by lazy {
        buildList {
            ImportAdapterDescriptorScope(FieldGetter.self(), this).use { scope ->
                importAdapter.run { scope.describe() }
            }
        }
    }

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    ) {
        forEachReversed(importProperties) { property ->
            when (property) {
                is ImportProperty.OfReference -> property.getter.get(import).referenceImpl.operand.emit(
                    block
                )

                is ImportProperty.OfFlow -> error("Passing a flow to a function is not supported yet")
            }
        }

        block.addInstruction(CallInstruction(namespace, identifier))

        forEachReversed(exports) { field ->
            field.variable.store(block)
        }
    }

    companion object {

        private fun <T> forEachReversed(
            elements: Collection<T>,
            block: (T) -> Unit
        ) {
            when (elements.size) {
                0 -> Unit
                1 -> block(elements.first())
                else -> elements.reversed().forEach(block)
            }
        }
    }
}