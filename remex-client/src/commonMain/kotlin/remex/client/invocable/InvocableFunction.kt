package remex.client.invocable

import remex.adapter.Descriptor
import remex.adapter.ExportAdapter
import remex.client.adapter.DescriptorScopeImpl
import remex.client.adapter.ReferenceImportAdapter
import remex.client.compiler.block.Block
import remex.client.compiler.block.impl
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.operand.emitLeaf
import remex.client.dsl.ServiceLambda
import remex.client.field.ExportField
import remex.client.field.FieldGetter
import remex.internal.instruction.CallInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.value.ValueType
import remex.reference.Reference

internal class InvocableFunction<Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val namespace: Short,
    private val identifier: Short,
    private val suspend: Boolean,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    descriptor: Descriptor<Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    private val shapes: List<Int> = emptyList()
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

    /**
     * The lambdas go below the input, which the server reads first. Each is read in order, an
     * absent one as null. The shapes of the type arguments of a generic function go on top.
     */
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

        shapes.asReversed().forEach { shape ->
            LiteralOperand(ValueType.OfInt.toValue(shape)).emit(block)
        }

        block.addInstruction(CallInstruction(namespace, identifier))

        exports.asReversed().forEach { field ->
            field.variable.store(block)
        }
    }
}