package shuttle.client.invocable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instruction.CallPendingInstruction
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.ImportAdapterDescriptorScope
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty1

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

    val importProperties: Set<KProperty1<Import, PrimitiveReference<*, *>>> by lazy {
        buildSet {
            ImportAdapterDescriptorScope(this).use { scope ->
                importAdapter.run { scope.describe() }
            }
        }
    }

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: Collection<UninitializedVariable<*>>
    ) {
        forEachReversed(importProperties.map { it.get(import).impl }) { reference ->
            reference.operand.emit(block)
        }

        block.addInstruction(CallPendingInstruction(namespace, identifier))

        forEachReversed(exports) { variable ->
            variable.store(block)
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