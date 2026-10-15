package shuttle.client.compiler.reference

import shuttle.client.adapter.ImportAdapterConverterScope
import shuttle.client.field.FieldGetter
import shuttle.client.field.Field
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.stream.StreamField
import shuttle.instruction.CloseStreamInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.NextStreamInstruction
import shuttle.instruction.ToJumpInstruction

internal class FlowReferenceImpl<T, E>(
    private val open: Operand,
    private val fields: MutableList<Field<T, *>>,
    private val streamFields: MutableList<StreamField<T, *>>,
    private val parentPath: String,
    private val convertElement: (ImportAdapterConverterScope<T, T>) -> E
) : FlowReference<E>() {

    override fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: E) -> Unit
    ) {
        val iteration = StreamIteration(
            collection = block.variables.createLocal("collection", OfInt),
            element = block.variables.createLocal("element", OfInt)
        )

        // Each loop builds its own element, so nested loops over the same flow stay independent.
        val element = ImportAdapterConverterScope(
            registry = block.variables,
            getter = FieldGetter.self(),
            fields = fields,
            streamFields = streamFields,
            parentPath = parentPath,
            source = ElementImportSource(iteration)
        ).use(convertElement)

        open.emit(block)
        iteration.collection.store(block)

        val flow = IterationFlow(block)

        // Registered after the iteration flow, so it runs once the end label is placed.
        block.addOnCloseListener {
            iteration.collection.emit(block)
            block.addInstruction(CloseStreamInstruction)
        }

        flow.applyCondition {
            iteration.collection.emit(block)
            block.addInstruction(NextStreamInstruction)
            iteration.element.store(block)
            block.addInstruction { IfFalseJumpInstruction(flow.endLabel.index) }
        }

        flow.applyBody { loop ->
            body(loop, element)
            block.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
        }

        iteration.active = false
    }
}
