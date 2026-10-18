package shuttle.client.invocable

import shuttle.client.adapter.ReferenceExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ImportAdapterDescriptorScope
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.reference.TransferableReference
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
    importAdapter: ReferenceImportAdapter<Input, Import>,
    exportAdapter: ReferenceExportAdapter<Export, Output>,
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    idGenerator = idGenerator,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    val importProperties: List<FieldGetter<Import, TransferableReference>> by lazy {
        buildList {
            ImportAdapterDescriptorScope(FieldGetter.self(), this).use { scope ->
                importAdapter.run { scope.create() }
            }
        }
    }

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    ) {
        forEachReversed(importProperties) { getter ->
            getter.get(import).referenceImpl.operand.emit(block)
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