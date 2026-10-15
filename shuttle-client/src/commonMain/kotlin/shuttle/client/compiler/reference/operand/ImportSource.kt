package shuttle.client.compiler.reference.operand

import kotlinx.coroutines.flow.Flow
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.PullOperand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.field.ImportField
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter
import shuttle.client.stream.Stream
import shuttle.client.stream.StreamLayout
import shuttle.instruction.ImportStreamInstruction
import shuttle.toShortChecking
import shuttle.value.ValueType

internal sealed interface ImportSource<Root> {

    fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand

    fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand
}

internal class RootImportSource<Root>(
    private val registry: VariableRegistry,
    private val imports: MutableList<ImportField<Root, *>>,
    private val streams: MutableList<Stream<Root, *>>
) : ImportSource<Root> {

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        val variable = registry.createLocal(path, valueType)
        imports.add(ImportField(variable, getter))
        return PullOperand(variable)
    }

    override fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val identifier = streams.size.toShortChecking {
            "Reached the maximum number of streams"
        }

        streams.add(createStream(getter, convertElement))
        return ImportStreamInstruction(identifier).toOperand()
    }
}

// Element fields and nested streams are identified by their position in convert order.
// Two flows converted by the same adapter share the same positions.
internal class ElementImportSource<Root>(private val iteration: StreamIteration) : ImportSource<Root> {

    private var fieldPosition = 0
    private var streamPosition = 0

    private fun nextPosition(position: Int): Short = position.toShortChecking {
        "Reached the maximum number of element fields"
    }

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = ImportNestedStreamOperand(iteration, nextPosition(streamPosition++))
}

// Collects what the client needs to serve an element, in the same order as ElementImportSource.
private class RegistrationImportSource<Root> : ImportSource<Root> {

    val encoders = mutableListOf<FieldEncoder<Root, *>>()
    val streams = mutableListOf<Stream<Root, *>>()

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        encoders.add(FieldEncoder(getter, valueType))
        return UnboundOperand
    }

    override fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        streams.add(createStream(getter, convertElement))
        return UnboundOperand
    }
}

private object UnboundOperand : Operand {

    override fun emit(block: Block<*>) {
        error("A registration operand cannot be emitted")
    }
}

private fun <Input, T> createStream(
    getter: FieldGetter<Input, Flow<T>>,
    convertElement: (ImportSource<T>) -> Unit
): Stream<Input, T> = Stream(getter) {
    val source = RegistrationImportSource<T>()
    convertElement(source)
    StreamLayout(source.encoders, source.streams)
}
