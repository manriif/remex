package shuttle.client.invocable

import shuttle.adapters.Descriptor
import shuttle.adapters.ExportAdapter
import shuttle.client.adapter.DescriptorScopeImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.instruction.CallInstruction
import shuttle.primitive.Primitive

internal class InvocableFunction<Input, Import, Export : Any, Output>(
    invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    name: String,
    private val namespace: Short,
    private val identifier: Short,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    descriptor: Descriptor<Import>,
    exportAdapter: ExportAdapter<Export, Output>,
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    idGenerator = idGenerator,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    val importProperties: List<FieldGetter<Import, Primitive>> by lazy {
        buildList {
            DescriptorScopeImpl(FieldGetter.self(), this).use { scope ->
                descriptor.run { scope.describe() }
            }
        }
    }

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    ) {
        forEachReversed(importProperties) { getter ->
            (getter.get(import) as Reference).referenceImpl.operand.emit(block)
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