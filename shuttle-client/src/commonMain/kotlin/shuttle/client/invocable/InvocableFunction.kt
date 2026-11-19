package shuttle.client.invocable

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.DescriptorScopeImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.impl
import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.client.dsl.ServiceLambda
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.internal.instruction.CallInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.reference.Reference

internal class InvocableFunction<Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val namespace: Short,
    private val identifier: Short,
    private val suspend: Boolean,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    descriptor: Descriptor<Import>,
    exportAdapter: ExportAdapter<Export, Output>,
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    private val getters: List<FieldGetter<Import, Reference?>> by lazy {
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
        expandInPlace(block, import, exports, lambdas = emptyList())
    }

    // The lambdas go below the input, which the server reads first. Each is read in order, an
    // absent one as null.
    fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>,
        lambdas: List<ServiceLambda?>
    ) {
        if (suspend) {
            block.task.checkSuspending {
                "Suspend function '$name' can be called only from a suspend lambda or a program"
            }
        }

        lambdas.asReversed().forEach { lambda ->
            lambda?.impl?.emit(block) ?: block.addInstruction(NullLiteralInstruction)
        }

        getters.asReversed().forEach { getter ->
            getter.get(import).emitLeaf(block)
        }

        block.addInstruction(CallInstruction(namespace, identifier))

        exports.asReversed().forEach { field ->
            field.variable.store(block)
        }
    }
}